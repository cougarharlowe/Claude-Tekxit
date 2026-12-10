// Ported from Schematica (github.com/Lunatrius/Schematica, MIT, Jadran "Lunatrius" Kotnik); see LICENSE-SCHEMATICA-MIT.
package tekxit.projectbench.client.printer;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;

import java.util.List;

public interface IValidBlockFacing {
    List<EnumFacing> getValidBlockFacings(List<EnumFacing> solidSides, IBlockState blockState);
}
