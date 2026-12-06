# v0.7.1 migration fixture

Generated with the preserved local v0.7.1 Economy and version-2 SaveCodec, not with the current writer. The private remote was inaccessible during this continuation.

The fixture has business counts 1–10, property counts 1–5, four stock positions (2–5 shares), quotes of 130 / 260 / 90 / 460, cash 54321 and tap level 3. Saved timestamps deliberately predate the current session. Android assertions permit normal offline earnings and live quote changes.

Host SimulationChecks reads this exact asset and checks legacy holdings, new-content defaults, inferred bases and a v0.8 round trip. Device coverage is implemented but has not run yet.

Regeneration: compile tools/GenerateV071Fixture.java together with the old Economy.java and SaveCodec.java into an isolated output directory; execute in.bharatempire.game.GenerateV071Fixture with this asset path as its sole argument. The generator rejects a codec whose VERSION is not 2.

SHA-256 provenance:

- phase2/BharatBusinessEmpire/app/src/main/java/in/bharatempire/game/Economy.java: 20860842dc199f4e1ecca3477d9120a241b0c0d11db91b7fa2ce1d5f0a93aaca
- phase2/BharatBusinessEmpire/app/src/main/java/in/bharatempire/game/SaveCodec.java: f0c5e3c2cc91a31ffb2af718cff9455c2ac156373b7bb15503830c01cdb35991
- phase3/BharatBusinessEmpire/tools/GenerateV071Fixture.java: 54f79f6e30055467f374467d7f3cc8c088d59f0ce20a28fa750c6f5c036cd541
- phase3/BharatBusinessEmpire/app/src/androidTest/assets/v071-migration.save: f5495a82b148a00d7de8a21c134cfa5c1a8dffe63d66a915cee82b3e386d24fb
