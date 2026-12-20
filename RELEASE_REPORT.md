# NBTUBE Build Report

**Date:** 2026-12-21  
**Repository:** https://github.com/nadjmbo-pixel/nbtube  
**Source commit:** `92c356e7cc98a67eb6bb68338fc1579f748c44a3`

## Verified build status

| Check | Result |
|---|---|
| Translation checks | Passed |
| Debug unit tests | Passed |
| Debug APK assembly | Passed |
| Debug APK artifact upload | Passed |
| Minified release APK assembly | In progress when this report was prepared |
| Rolling Release publication | In progress when this report was prepared |

## GitHub Actions

- Build workflow: https://github.com/nadjmbo-pixel/nbtube/actions/runs/50696792798
- APK publication workflow: https://github.com/nadjmbo-pixel/nbtube/actions/runs/50696792808

## Release asset currently published

The existing `nightly` release currently contains `app-debug.apk` (about 41.1 MiB; SHA-256: `daffae92b50ef983e582a95c6abb1352a2859a4a4f0d2d290333d952dc8d180e`). The publication run for the newer source commit had not completed at report time, so this report does not claim that the new APK has been published or that all app features have been device-tested.

## Important distinction

A successful CI build verifies compilation and the checks listed above. It does not replace installation and runtime testing on a physical Android device.
