// Ported from Schematica (github.com/Lunatrius/Schematica, MIT, Jadran "Lunatrius" Kotnik); see LICENSE-SCHEMATICA-MIT.
package tekxit.projectbench.client.printer;

import net.minecraft.block.state.IBlockState;

public interface IExtraClick {
    int getExtraClicks(IBlockState blockState);
}
