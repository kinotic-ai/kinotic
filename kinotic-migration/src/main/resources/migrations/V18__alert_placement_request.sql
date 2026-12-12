-- The room the last refused workload asked for, on a PLACEMENT_REFUSED alert.
ALTER TABLE kinotic_alert ADD COLUMN placementRequest OBJECT (cpus DOUBLE NOT INDEXED, memoryMb INTEGER NOT INDEXED, diskMb INTEGER NOT INDEXED);
ALTER TABLE kinotic_system_alert ADD COLUMN placementRequest OBJECT (cpus DOUBLE NOT INDEXED, memoryMb INTEGER NOT INDEXED, diskMb INTEGER NOT INDEXED);
