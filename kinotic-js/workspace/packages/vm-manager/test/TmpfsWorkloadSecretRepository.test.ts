import { afterEach, beforeEach, describe, expect, it } from 'bun:test'
import { existsSync, mkdirSync, readdirSync, rmSync, statfsSync, statSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { TmpfsWorkloadSecretRepository } from '@/internal/api/storage/TmpfsWorkloadSecretRepository'

const TMPFS_MAGIC = 0x01021994
const SHM = '/dev/shm'
const memoryBacked = existsSync(SHM) && statfsSync(SHM).type === TMPFS_MAGIC

// Needs a memory-backed filesystem to keep the secrets on, which Linux has at /dev/shm
describe.skipIf(!memoryBacked)('TmpfsWorkloadSecretRepository', () => {

    let dir: string
    let repository: TmpfsWorkloadSecretRepository

    beforeEach(() => {
        dir = join(SHM, `workload-secrets-${crypto.randomUUID()}`)
        repository = new TmpfsWorkloadSecretRepository(dir)
    })

    afterEach(() => rmSync(dir, { recursive: true, force: true }))

    it('keeps the secrets of a workload until they are deleted', () => {
        repository.save('wl-1', { TOKEN: 'first' })
        repository.save('wl-1', { TOKEN: 'second', OTHER: 'value' })

        expect(repository.find('wl-1')).toEqual({ TOKEN: 'second', OTHER: 'value' })
        expect(repository.find('wl-2')).toBeNull()

        repository.delete('wl-1')
        repository.delete('wl-1')
        expect(repository.find('wl-1')).toBeNull()
        expect(readdirSync(dir)).toEqual([])
    })

    it('holds them for the next process to find', () => {
        repository.save('wl-1', { TOKEN: 'kept' })

        expect(new TmpfsWorkloadSecretRepository(dir).find('wl-1')).toEqual({ TOKEN: 'kept' })
    })

    it('keeps them where only its own user can read them', () => {
        repository.save('wl-1', { TOKEN: 'kept' })

        expect(statSync(dir).mode & 0o777).toBe(0o700)
        expect(statSync(join(dir, 'wl-1.json')).mode & 0o777).toBe(0o600)
    })

    it('closes a directory that was open to others', () => {
        const open = join(SHM, `workload-secrets-${crypto.randomUUID()}`)
        mkdirSync(open, { mode: 0o755 })
        try {
            new TmpfsWorkloadSecretRepository(open)
            expect(statSync(open).mode & 0o777).toBe(0o700)
        } finally {
            rmSync(open, { recursive: true, force: true })
        }
    })

    it('finds the workloads whose secrets were saved before a time', async () => {
        repository.save('wl-old', { TOKEN: 'a' })
        await Bun.sleep(30)
        const between = Date.now()
        await Bun.sleep(30)
        repository.save('wl-new', { TOKEN: 'b' })

        expect(repository.findIdsSavedBefore(between)).toEqual(['wl-old'])
        expect(repository.findIdsSavedBefore(Date.now() + 1_000).sort()).toEqual(['wl-new', 'wl-old'])
    })

    it('refuses a workload id that names a file outside its directory', () => {
        expect(() => repository.save('../escaped', { TOKEN: 'a' })).toThrow('cannot name a secrets file')
        expect(() => repository.find('a/b')).toThrow('cannot name a secrets file')
    })

    it.skipIf(statfsSync(tmpdir()).type === TMPFS_MAGIC)('refuses a directory on a disk', () => {
        const onDisk = join(tmpdir(), `workload-secrets-${crypto.randomUUID()}`)
        try {
            expect(() => new TmpfsWorkloadSecretRepository(onDisk)).toThrow('not on a memory-backed filesystem')
        } finally {
            rmSync(onDisk, { recursive: true, force: true })
        }
    })
})
