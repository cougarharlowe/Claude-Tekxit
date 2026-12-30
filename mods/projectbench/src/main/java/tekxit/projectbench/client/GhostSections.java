package tekxit.projectbench.client;

import net.minecraft.util.math.AxisAlignedBB;
import tekxit.projectbench.survey.Placement;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Chunk-aligned 16-cube slices, clipped to a transformed placement. Maxima are exclusive. */
final class GhostSections {
    static final class Section {
        final int x0, y0, z0, x1, y1, z1;
        final AxisAlignedBB box;
        int lists = -1;
        int models, done, missing, wrong, turn, extra, unchecked;
        boolean scanned;

        Section(Placement p, int x, int y, int z) {
            x0 = Math.max(0, x);
            y0 = Math.max(0, y);
            z0 = Math.max(0, z);
            x1 = Math.min(p.worldSizeX(), x + 16);
            y1 = Math.min(p.sizeY, y + 16);
            z1 = Math.min(p.worldSizeZ(), z + 16);
            box = new AxisAlignedBB(p.anchor.add(x0, y0, z0), p.anchor.add(x1, y1, z1)).grow(0.25);
        }

        void apply(GhostRenderer.Ghost g, int sign) {
            g.done += sign * done;
            g.toBuild += sign * missing;
            g.wrong += sign * wrong;
            g.wrongFacing += sign * turn;
            g.shouldBeEmpty += sign * extra;
            g.unchecked += sign * unchecked;
            g.models += sign * models;
        }
    }

    final List<Section> all = new ArrayList<>();
    final Set<Section> pending = new LinkedHashSet<>();
    final Set<Section> limited = new LinkedHashSet<>();
    final int cx, cy, cz, nx, ny, nz;
    int remaining;

    GhostSections(Placement p) {
        int ax = p.anchor.getX(), ay = p.anchor.getY(), az = p.anchor.getZ();
        cx = ax >> 4;
        cy = ay >> 4;
        cz = az >> 4;
        nx = ((ax + p.worldSizeX() - 1) >> 4) - cx + 1;
        ny = ((ay + p.sizeY - 1) >> 4) - cy + 1;
        nz = ((az + p.worldSizeZ() - 1) >> 4) - cz + 1;
        for (int y = 0; y < ny; y++) for (int z = 0; z < nz; z++) for (int x = 0; x < nx; x++) {
            all.add(new Section(p, (x + cx) * 16 - ax, (y + cy) * 16 - ay, (z + cz) * 16 - az));
        }
        pending.addAll(all);
        remaining = all.size();
    }

    // Include the shared edge so faces hidden by the old neighbour can reappear.
    void dirty(int x0, int y0, int z0, int x1, int y1, int z1) {
        int xMax = Math.min(nx - 1, ((x1 + 1) >> 4) - cx);
        int yMax = Math.min(ny - 1, ((y1 + 1) >> 4) - cy);
        int zMax = Math.min(nz - 1, ((z1 + 1) >> 4) - cz);
        for (int y = Math.max(0, ((y0 - 1) >> 4) - cy); y <= yMax; y++)
            for (int z = Math.max(0, ((z0 - 1) >> 4) - cz); z <= zMax; z++)
                for (int x = Math.max(0, ((x0 - 1) >> 4) - cx); x <= xMax; x++)
                    pending.add(all.get((y * nz + z) * nx + x));
    }

    Section take() {
        Section s = pending.iterator().next();
        pending.remove(s);
        limited.remove(s);
        if (!s.scanned) {
            s.scanned = true;
            remaining--;
        }
        return s;
    }
}
