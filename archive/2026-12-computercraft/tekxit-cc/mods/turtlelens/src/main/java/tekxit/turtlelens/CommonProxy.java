package tekxit.turtlelens;

import tekxit.turtlelens.network.PacketPhotoRequest;

/** Server side of the proxy: a dedicated server has no camera, so photo requests are never handled here. */
public class CommonProxy {
    public void preInit() {
    }

    public void init() {
    }

    /** Called on the client when the server asks this game for a picture. */
    public void handlePhotoRequest(PacketPhotoRequest message) {
    }
}
