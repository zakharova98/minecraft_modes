Minecraft Modes — Fabric 26.3

This archive is a development build based on the supplied project.

Included in the source tree:
- Existing Grabber block/entity carry implementation and BlockEntity data handling from the supplied v1 iteration.
- Client-side two-arm pose mixin (GrabberArmsMixin).
- Fabric 26.3 / Java 25 project configuration inherited from the source project.

IMPORTANT: This is NOT a verified final release. It has not been compiled or tested against Minecraft 26.3 in this environment. The two-arm pose is a local player-model pose only; it does not yet implement a complete synchronized carry animation for other players. Carrying arbitrary BlockEntity blocks safely may depend on block-specific behavior. Entity persistence across server restarts is not implemented. Test in a backup world first.

Open the folder in IntelliJ IDEA with JDK 25, refresh Gradle, then run build and runClient.
