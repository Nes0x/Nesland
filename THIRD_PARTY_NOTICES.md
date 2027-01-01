# Third-party notices and license status

This file tracks copyright attribution and license clearance for Nesland.

## Distribution candidate

The combined application includes GPL-3.0-only Island Kit modules. The repository includes the [GPL version 3 text](LICENSE). The original Essentials code retains its [MIT notice](licenses/LICENSE-MIT-essentials) and source headers. This inventory does not constitute clearance of the complete APK.

## Upstream Essentials MIT notice

```text
MIT License

Copyright (c) 2025 Sameera Sandakelum

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## Components to ship and verify

- Nesland Island Kit 1.0.0 by Nes0x. SDK and SDK Compose retain MIT attribution to Sameera Sandakelum. Cards core, UI and Tasker plugin are GPL-3.0-only. Supply the precise corresponding source trees, including build scripts and wrappers.
- TaskerPluginLibrary 0.4.10. Check the [upstream GPL terms](https://github.com/joaomgcd/TaskerPluginSample/blob/master/LICENSE) against the resolved artifact.
- Location alarms and the travel compass use Android's LocationManager through AndroidX Core (Apache-2.0). The Google Play services location client and its transitive artifacts are no longer required.
- Material Icons Round font and code points, Google LLC, Apache-2.0. License text is packaged in app/src/main/assets/licenses. Preserve notices for bundled fonts and images.
- AndroidX, Compose, Kotlin, Gson, Coil, Lottie, MaterialKolor, Reorderable, Shizuku, Porter bridge, libsu, HiddenApiBypass and AboutLibraries are included in the dependency review. The libsu 6.0.0 [upstream license](https://github.com/topjohnwu/libsu/blob/6.0.0/LICENSE) is Apache-2.0. Reconcile all direct and transitive release artifacts with their license files and in-app notices before approval.

The app carries no Sentry or BetterStack integration. The stable update flow uses Android DownloadManager and the platform installer.

- Google Sans Flex is licensed under the SIL Open Font License 1.1; see [full notice](app/src/main/assets/licenses/GOOGLE-SANS-FLEX-OFL.txt) and [upstream source](https://github.com/googlefonts/googlesans-flex). The unused legacy Growth, Inflate and Rotation fonts and their obsolete clock preview assets are excluded from the release tree. Historical revisions are not approved for public distribution.

- RE2/J 1.9 by Google, derived from Go RE2, BSD-style license. Used for bounded, linear-time user-authored text extraction. Preserve the [license packaged in the app](app/src/main/assets/licenses/RE2J-LICENSE.txt).
