# Changelog

## [6.1.0](https://github.com/matinzd/react-native-health-connect/compare/v6.0.0...v6.1.0) (2026-12-18)


### Features

* **android:** add ActivityIntensity record support ([#249](https://github.com/matinzd/react-native-health-connect/issues/249)) ([b3d9d23](https://github.com/matinzd/react-native-health-connect/commit/b3d9d23698d16d2dcc4ff6c254bf1e43716853b4))

## [6.0.0](https://github.com/matinzd/react-native-health-connect/compare/v5.0.0...v6.0.0) (2026-12-11)


### ⚠ BREAKING CHANGES

* **android:** React Native 0.89 or higher is required. The peer dependency range is now ">=0.89.0". Apps on React Native 0.88 or lower must stay on 5.x (or 4.x for the old architecture).

### Features

* add missing DeviceType, TemperatureMeasurementLocation, and SleepStageType constants ([#331](https://github.com/matinzd/react-native-health-connect/issues/331)) ([523eb14](https://github.com/matinzd/react-native-health-connect/commit/523eb14608d9975a2c30e8bb8d4febd1146c8d76))
* add SkinTemperature and missing Nutrition aggregate metrics ([#333](https://github.com/matinzd/react-native-health-connect/issues/333)) ([954ee1c](https://github.com/matinzd/react-native-health-connect/commit/954ee1c20029e537935350ddfe9e74180c9e56bf))
* **android:** expose Health Connect feature availability ([#360](https://github.com/matinzd/react-native-health-connect/issues/360)) ([3c3e855](https://github.com/matinzd/react-native-health-connect/commit/3c3e8550c21229663c95412aebe8a2be057e3bbd))
* **android:** launch Health Connect dialogs via registerForActivityResult ([#266](https://github.com/matinzd/react-native-health-connect/issues/266)) ([279c154](https://github.com/matinzd/react-native-health-connect/commit/279c1546c65a35abf9cca90e465db82e565ee120))
* **android:** pass Health Connect error details and give each error its own code ([#362](https://github.com/matinzd/react-native-health-connect/issues/362)) ([02ba54c](https://github.com/matinzd/react-native-health-connect/commit/02ba54c3bb8d798179d8f6e0440a9cec36dfd076))
* **example:** rebuild example app as showcase and test harness ([#285](https://github.com/matinzd/react-native-health-connect/issues/285)) ([da8ca40](https://github.com/matinzd/react-native-health-connect/commit/da8ca40994fc711280dffede44aca20ce503c23a))
* support PlannedExerciseSession records ([#315](https://github.com/matinzd/react-native-health-connect/issues/315)) ([ecca346](https://github.com/matinzd/react-native-health-connect/commit/ecca346a22962fec7e73f106e2c605f4aa8c8534))
* support plannedExerciseSessionId on ExerciseSession records ([#332](https://github.com/matinzd/react-native-health-connect/issues/332)) ([605b374](https://github.com/matinzd/react-native-health-connect/commit/605b3748158d1fe6920a58c82f23080248556a8b))


### Bug Fixes

* **android:** give library exceptions stable error codes ([842103c](https://github.com/matinzd/react-native-health-connect/commit/842103ca04f6bce3afb15d530ed3b063feb59694))
* **android:** honour dataOriginFilter in getChanges ([8627e80](https://github.com/matinzd/react-native-health-connect/commit/8627e80635aa89396f5f8fe7fa909f29d45a956f))
* **android:** pass zone offsets from JS to Health Connect on write ([#323](https://github.com/matinzd/react-native-health-connect/issues/323)) ([d92ebc8](https://github.com/matinzd/react-native-health-connect/commit/d92ebc896222bad6e10fe3c3d9c82781b1c95098))
* **android:** read exercise laps and segments from their own keys ([6410f5c](https://github.com/matinzd/react-native-health-connect/commit/6410f5c0da8027e70a9d4c0c760f5c94f9896803))
* **android:** read sleep session notes from notes key ([6a35fb4](https://github.com/matinzd/react-native-health-connect/commit/6a35fb44415b374aa761e7e29387fe497278bdf4))
* **android:** read steps cadence sample rate from rate key ([b50ce78](https://github.com/matinzd/react-native-health-connect/commit/b50ce78544bc679c209f5a7a47cff07c1e9efbfa))
* **android:** reject deletes with an unknown record type ([23496d0](https://github.com/matinzd/react-native-health-connect/commit/23496d0d26f76aad26c77c43d02073620214232c))
* **android:** return SYSTOLIC_MAX in BloodPressure aggregates ([d563979](https://github.com/matinzd/react-native-health-connect/commit/d563979b564dc440e3a23f4d62c687794f375454))
* **android:** skip unsupported records in getChanges upsertions ([35a03ae](https://github.com/matinzd/react-native-health-connect/commit/35a03ae0ac9e8b954b6e1bdd48bbfda70a2f10d4))
* **docs:** fix mobile navbar drawer clipping under backdrop-filter ([#321](https://github.com/matinzd/react-native-health-connect/issues/321)) ([e08f6aa](https://github.com/matinzd/react-native-health-connect/commit/e08f6aa4b7b0e64a63e658e3fcc72d8e3187897c))
* **js:** resolve empty insertRecords and reject mixed types with code ([d53138e](https://github.com/matinzd/react-native-health-connect/commit/d53138eec67e7f3fdc371222b9319739a37f2b46))
* **permissions:** return granted ReadHealthDataHistory permission ([c6303a4](https://github.com/matinzd/react-native-health-connect/commit/c6303a4967ca12b48744280683b47fdd5d11d04f))
* **types:** keep MenstruationPeriod zone offsets on the result type only ([41d229f](https://github.com/matinzd/react-native-health-connect/commit/41d229fec4a32b2ac34af94f294802133313a3f0))
* **types:** make MenstruationPeriodRecord an interval record ([4b103ce](https://github.com/matinzd/react-native-health-connect/commit/4b103cec3abb35571065aa8701949d6169b809e3))
* **types:** make metadata required on read result types ([#324](https://github.com/matinzd/react-native-health-connect/issues/324)) ([9ca2f21](https://github.com/matinzd/react-native-health-connect/commit/9ca2f216167d1f1c48e569bde9c7a719a6d5ad00))
* **types:** type revokeAllPermissions as Promise&lt;void&gt; ([bcb9684](https://github.com/matinzd/react-native-health-connect/commit/bcb96846c99acf978e30ffa09afd3b6cabb754c6))
