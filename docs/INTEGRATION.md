# Host integration contract

| Field | Value |
| --- | --- |
| Saver ID | `night-gallery` |
| Repository | `jeremykenedy/night-gallery` |
| Package | `com.jeremykenedy.nightgallery` |
| Dream | `com.jeremykenedy.nightgallery/.GalleryDreamService` |
| Settings | `com.jeremykenedy.nightgallery/.SettingsActivity` |
| APK | `night-gallery.apk` |
| Checksum | `night-gallery.apk.sha256` |
| Preview | `res/drawable-nodpi/screensaver_preview.jpg` |
| Schema | `content://com.jeremykenedy.nightgallery.settings/schema` |
| Values | `content://com.jeremykenedy.nightgallery.settings/settings` |

Use [the 1.0.0 release](https://github.com/jeremykenedy/night-gallery/releases/tag/v1.0.0) and verify the APK against its checksum. The signing certificate SHA256 is `679eb2d07bacc45e64c7e8fb5c411d43532e67b78f9044b813c0292adcfae613`.

Query the provider for accepted values, then write one key at a time. Settings apply when the next preview or dream begins.

```sh
adb -s YOUR_TV_IP:5555 shell content query --uri content://com.jeremykenedy.nightgallery.settings/schema
adb -s YOUR_TV_IP:5555 shell content update --uri content://com.jeremykenedy.nightgallery.settings/settings --bind key:s:palette --bind value:s:jade
```

The provider exposes only visual preferences. Fire TV UI discovers the installed DreamService independently of its download catalog. For a new catalog pin, check the exact release size and digest, regenerate the preview from the reviewed scene, and verify selection, preview and Back on TV. The Toolkit registry uses the same ID, component and APK name.

The preview activity is `com.jeremykenedy.nightgallery/.PreviewActivity`. API 23 is the minimum. The Apache-2.0 release APK has 1127527 bytes. Its SHA-256 digest is `d8776ccf92f394cea95bad32a58a387f794137effc3a1c2941b6021bf63a2b3d`.
