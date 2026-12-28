# Foldable camera placement

Island placement supports per-display profiles. Devices that expose different real display dimensions can store independent positions and sizes for the cover and inner screens. An unconfigured display inherits the existing global configuration.

When separate portrait and landscape placement is enabled, changes apply to the active display and orientation. Unconfigured orientations inherit the display profile, then the global setting. Auto detection uses the active display cutout when Android exposes it; manual placement is available when it does not.

Visibility is evaluated when the device rotates or folds. Devices with equal real dimensions across both displays share the same size-based profile key. Test both displays and orientations on the actual device.
