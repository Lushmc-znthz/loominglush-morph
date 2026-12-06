LoomingLush Morph - Minecraft Java 1.21.11 (Fabric)

This is the mod source project. The distributable .jar is produced by the build workflow.

Build requirements:
- Java 21
- Gradle 8.14.3
- Minecraft 1.21.11
- Fabric Loader (declared in gradle.properties)
- Fabric API (declared in gradle.properties)

Build locally from this folder:
  gradle build

The output mod jar is:
  build/libs/loominglush-1.0.0.jar

GitHub Actions:
1. Upload this project folder to a GitHub repository.
2. Open the repository's Actions tab.
3. Run "Build LoomingLush Morph" (workflow_dispatch), or push a commit.
4. Open the completed workflow run and download the artifact named
   "loominglush-morph-mc-1.21.11".
5. The artifact contains the .jar file.

Commands in game:
  /LoomingLush <mob>
  /LoomingLush reset

All players who should see the disguise need the mod installed. The server also needs it.
