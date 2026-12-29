# #147 Keep every saved Firestore model in release builds

Branch `feature/cmarques/147-keep-firestore-models` from `develop` (0c69327). Found while reviewing #143 (the move to
`api/` + `frontend/`), which waits for this and for the user's answers on its open choices.

- R8 renamed 17 stored classes and removed their no-argument constructor (12 models named in #143, 5 nested in them).
- `KeepRulesTest` finds the models from the `toObject(...)` calls and the list itself, and follows nested types.

## Checklist

- [x] `rules.keep` + test; test seen failing without the fix
- [x] test (597), lint, assembleDebug, assembleRelease pass; mapping checked: all 30 kept, constructors intact
- [ ] PR (`Closes #147`)
- [ ] User: Manual step on a release build
