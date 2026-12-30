package org.kinotic.management.api.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * An npm package one of a project's {@code package.json} files asks for, or a {@code @kinotic-ai} package that none of
 * them does.
 */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class PackageVersion {

    /** The path of the {@code package.json}, from the repository's root, or null when none asks for the package. */
    private String path;

    /** The name of the package, such as {@code vue} or {@code @kinotic-ai/core}. */
    private String name;

    /** The version or range the {@code package.json} asks for, such as {@code ^5.9.3}, or null when none does. */
    private String requested;

    /** The newest version of the package, or null when npm has no such package. */
    private String newest;

}
