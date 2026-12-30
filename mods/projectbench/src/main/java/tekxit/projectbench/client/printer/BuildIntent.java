package tekxit.projectbench.client.printer;

import java.util.Objects;
import tekxit.projectbench.survey.Placement;
import tekxit.projectbench.survey.Survey;
import tekxit.projectbench.util.BlockStateHelper;

public final class BuildIntent {
    private BuildIntent() {}

    public static boolean agree(Survey a, int i, Placement pa, Survey b, int j, Placement pb) {
        return BlockStateHelper.areBlockStatesEqual(pa.transform(a.palette.get(i)), pb.transform(b.palette.get(j)))
                && Objects.equals(a.paletteParts.get(i), b.paletteParts.get(j))
                && Objects.equals(a.paletteItems.get(i), b.paletteItems.get(j))
                && Objects.equals(pa.transformFace(a.paletteFaces.get(i)), pb.transformFace(b.paletteFaces.get(j)));
    }
}
