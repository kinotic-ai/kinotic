#!/usr/bin/env python3
"""Makes the paths inside OCI images relative, which Proxmox requires of an image it creates a container from.

    kinotic-relative-layer-paths.py <volume id>...

Cloud Native Buildpacks, which builds Kinotic's images, names a layer's files by absolute path (/layers/...).
Each archive is rewritten in place with the leading slashes removed; an image that has none is left as it is.
"""
import gzip
import hashlib
import io
import json
import os
import shutil
import subprocess
import sys
import tarfile
import tempfile

BLOCK = 1 << 20


def digest_of(data):
    return "sha256:" + hashlib.sha256(data).hexdigest()


def blob_name(digest):
    return "blobs/" + digest.replace(":", "/")


def has_absolute_path(layer):
    with tarfile.open(fileobj=layer, mode="r:*") as entries:
        return any(entry.name.startswith("/") for entry in entries)


def rewrite_layer(layer):
    """The layer gzipped with relative paths, and the digest of its uncompressed tar."""
    with tempfile.TemporaryFile() as raw:
        with tarfile.open(fileobj=layer, mode="r:*") as source, \
                tarfile.open(fileobj=raw, mode="w", format=tarfile.PAX_FORMAT) as target:
            for entry in source:
                data = source.extractfile(entry) if entry.isreg() else None
                entry.name = entry.name.lstrip("/") or "."
                # A hard link names another entry of the layer; a symlink's target is a path in the container
                if entry.islnk():
                    entry.linkname = entry.linkname.lstrip("/")
                # These two would override the names set above
                entry.pax_headers = {k: v for k, v in entry.pax_headers.items() if k not in ("path", "linkpath")}
                target.addfile(entry, data)
        raw.seek(0)
        diff_id = hashlib.sha256()
        compressed = io.BytesIO()
        with gzip.GzipFile(fileobj=compressed, mode="wb", mtime=0, compresslevel=6) as out:
            while block := raw.read(BLOCK):
                diff_id.update(block)
                out.write(block)
    return compressed.getvalue(), "sha256:" + diff_id.hexdigest()


def rewrite_image(path):
    """Rewrites the archive and returns how many of its layers had absolute paths."""
    with tarfile.open(path) as source:
        def blob(digest):
            return source.extractfile(blob_name(digest))

        index = json.load(source.extractfile("index.json"))
        [descriptor] = index["manifests"]
        manifest = json.load(blob(descriptor["digest"]))
        absolute = [i for i, layer in enumerate(manifest["layers"]) if has_absolute_path(blob(layer["digest"]))]
        if absolute:
            config = json.load(blob(manifest["config"]["digest"]))
            rewritten = path + ".rewrite"
            with tarfile.open(rewritten, "w") as target:
                written = set()

                def put(name, data):
                    if name not in written:
                        written.add(name)
                        info = tarfile.TarInfo(name)
                        info.size = len(data)
                        info.mode = 0o644
                        target.addfile(info, io.BytesIO(data))

                put("oci-layout", source.extractfile("oci-layout").read())
                for i, layer in enumerate(manifest["layers"]):
                    if i in absolute:
                        data, config["rootfs"]["diff_ids"][i] = rewrite_layer(blob(layer["digest"]))
                        layer.update(digest=digest_of(data), size=len(data),
                                     mediaType="application/vnd.oci.image.layer.v1.tar+gzip")
                    else:
                        data = blob(layer["digest"]).read()
                    put(blob_name(layer["digest"]), data)
                for described, content in ((manifest["config"], config), (descriptor, manifest)):
                    data = json.dumps(content, separators=(",", ":")).encode()
                    described.update(digest=digest_of(data), size=len(data))
                    put(blob_name(described["digest"]), data)
                put("index.json", json.dumps(index).encode())
            shutil.copymode(path, rewritten)
            os.replace(rewritten, path)
    return len(absolute)


for volume in sys.argv[1:]:
    archive = subprocess.run(["pvesm", "path", volume], check=True, capture_output=True, text=True).stdout.strip()
    layers = rewrite_image(archive)
    print(f"{os.path.basename(archive)}: " + (f"made the paths of {layers} layers relative" if layers else "paths are relative"))
