package pl.laina.reforge.catalog;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OwnerDeploymentWorkflowTest {
    private static final Path DEPLOY_SCRIPT = Path.of("tools/deploy-to-server.ps1");

    @TempDir
    Path temporaryDirectory;

    @Test
    void ownerWorkflowHasNoDeveloperServerPathAndNeverStartsMinecraft() throws Exception {
        String deploy = read(DEPLOY_SCRIPT);
        String builder = read(Path.of("tools/build-owner-package.ps1"));

        assertFalse((deploy + builder).matches("(?is).*[a-z]:\\\\[^\\s]+\\\\minecraftTest.*"));
        assertFalse(deploy.contains("Start-Process"));
        assertFalse(deploy.contains("java -jar"));
        assertTrue(deploy.contains("Read-Host 'Podaj pelna sciezke katalogu serwera Paper'"));
        assertTrue(deploy.contains("Serwer nie zostal uruchomiony. Uruchom go wlasnym sposobem."));
        assertTrue(deploy.indexOf("Assert-ServerStopped $server")
                < deploy.indexOf("New-Item -ItemType Directory -Path $backup"));
        assertTrue(deploy.contains("Kontrola integralnosci wdrozonego JAR"));
        assertTrue(deploy.contains("Kontrola integralnosci wdrozonego runtime"));
    }

    @Test
    void developerAcceptanceScriptsRequireExplicitServerRoot() throws Exception {
        for (String script : List.of("tools/prepare-player-test.ps1", "tools/restore-after-player-test.ps1")) {
            String text = read(Path.of(script));
            assertTrue(text.contains("[string]$ServerRoot,"), script);
            assertTrue(text.contains("Podaj -ServerRoot. Skrypt DEV nie zaklada lokalizacji serwera."), script);
            assertFalse(text.contains("[string]$ServerRoot ="), script);
            assertFalse(text.contains("minecraftTest"), script);
        }
    }

    @Test
    void deployBacksUpExistingFilesAndSkipsUnvalidatedRuntime() throws Exception {
        Fixture fixture = fixture("old-runtime");

        ProcessResult result = deploy(fixture, null);

        assertEquals(0, result.exitCode(), result.output());
        assertTrue(result.output().contains("[OK] Runtime: SKIPPED"));
        assertEquals("new-jar", Files.readString(fixture.server().resolve("plugins/LainaReforge.jar")));
        assertEquals("old-runtime", Files.readString(fixture.server()
                .resolve("plugins/LainaReforge/recycling-runtime.yml")));
        Path backup = onlyDirectory(fixture.root().resolve("target/owner-deploy-backup"));
        assertEquals("old-jar", Files.readString(backup.resolve("LainaReforge.jar")));
        assertEquals("old-runtime", Files.readString(backup.resolve("recycling-runtime.yml")));
    }

    @Test
    void explicitRuntimeWithoutValidReceiptFailsBeforeOverwrite() throws Exception {
        Fixture fixture = fixture("old-runtime");
        Path runtime = fixture.root().resolve("candidate-runtime.yml");
        Files.writeString(runtime, "items: {}\n", StandardCharsets.UTF_8);
        byte[] jarBefore = Files.readAllBytes(fixture.server().resolve("plugins/LainaReforge.jar"));

        ProcessResult result = deploy(fixture, runtime);

        assertEquals(1, result.exitCode(), result.output());
        assertTrue(result.output().contains("Runtime nie ma poprawnego potwierdzenia walidacji"));
        assertArrayEquals(jarBefore, Files.readAllBytes(fixture.server().resolve("plugins/LainaReforge.jar")));
        assertEquals("old-runtime", Files.readString(fixture.server()
                .resolve("plugins/LainaReforge/recycling-runtime.yml")));
    }

    @Test
    void validatedRuntimeIsDeployedWithJar() throws Exception {
        Fixture fixture = fixture("old-runtime");
        Path runtime = fixture.root().resolve("candidate-runtime.yml");
        Files.writeString(runtime, "items: {}\n", StandardCharsets.UTF_8);
        Files.writeString(Path.of(runtime + ".validated.sha256"), sha256(runtime) + "\n", StandardCharsets.UTF_8);

        ProcessResult result = deploy(fixture, runtime);

        assertEquals(0, result.exitCode(), result.output());
        assertTrue(result.output().contains("DEPLOYMENT_READY"));
        assertEquals("items: {}\n", Files.readString(fixture.server()
                .resolve("plugins/LainaReforge/recycling-runtime.yml")));
    }

    @Test
    void ownerPackageIsMinimalPortableAndFreeOfLocalPaths() throws Exception {
        Path jar = temporaryDirectory.resolve("package-source.jar");
        Files.writeString(jar, "jar", StandardCharsets.UTF_8);
        Path output = Path.of("target/owner-package-test-" + System.nanoTime()).toAbsolutePath();

        ProcessResult result = runPowerShell(Path.of("tools/build-owner-package.ps1"),
                "-RepositoryRoot", Path.of("").toAbsolutePath().toString(), "-OutputPath", output.toString(),
                "-JarPath", jar.toString(), "-SkipBuild");

        assertEquals(0, result.exitCode(), result.output());
        for (String required : List.of("START-REVIEW.cmd", "COMPILE-RUNTIME.cmd", "DEPLOY-TO-SERVER.cmd",
                "reviewer/index.html", "LainaReforge.jar", "README.txt",
                "tools/deploy-to-server.ps1", "tools/compile-owner-runtime.ps1",
                "data/recycling-decision-queue.yml")) {
            assertTrue(Files.isRegularFile(output.resolve(required)), required);
        }
        assertFalse(Files.exists(output.resolve("items.zip")));
        try (var files = Files.walk(output)) {
            assertFalse(files.anyMatch(path -> path.getFileName().toString().toLowerCase()
                    .matches(".*(fixture|player-acceptance).*")));
        }
        try (var files = Files.walk(output)) {
            for (Path file : files.filter(Files::isRegularFile)
                    .filter(path -> List.of(".cmd", ".ps1", ".txt", ".html", ".yml")
                            .stream().anyMatch(path.toString().toLowerCase()::endsWith)).toList()) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                assertFalse(text.matches("(?is).*([A-Z]:\\\\(?:Users|UserData|[^\\\\\\s]+Projects)\\\\|minecraftTest).*"), file.toString());
            }
        }
    }

    @Test
    void ownerRuntimeCompilerUsesTemporaryOutputAndWritesValidationReceipt() throws Exception {
        String compiler = read(Path.of("tools/compile-owner-runtime.ps1"));

        assertTrue(compiler.contains("$temporaryRuntime"));
        assertTrue(compiler.indexOf("if ($LASTEXITCODE -ne 0") < compiler.indexOf("Copy-Item -LiteralPath $temporaryRuntime"));
        assertTrue(compiler.contains(".validated.sha256"));
        assertTrue(compiler.contains("RUNTIME_READY"));
    }

    @Test
    void productionDecisionAndRuntimeRemainFailClosed() throws Exception {
        String decisions = read(Path.of("recycling-decisions.yml"));
        String runtime = read(Path.of("src/main/resources/recycling-runtime.yml"));

        assertEquals(0, decisions.lines().filter(line -> line.startsWith("  \"")).count());
        assertTrue(runtime.contains("items: {}"));
    }

    private Fixture fixture(String runtime) throws Exception {
        Path root = temporaryDirectory.resolve("owner-root-" + System.nanoTime());
        Path server = temporaryDirectory.resolve("server-" + System.nanoTime());
        Path plugins = server.resolve("plugins");
        Files.createDirectories(plugins.resolve("LainaReforge"));
        Files.writeString(server.resolve("server.properties"), "server-port=61991\n", StandardCharsets.UTF_8);
        Files.writeString(plugins.resolve("LainaReforge.jar"), "old-jar", StandardCharsets.UTF_8);
        Files.writeString(plugins.resolve("LainaReforge/recycling-runtime.yml"), runtime, StandardCharsets.UTF_8);
        Files.createDirectories(root);
        Path jar = root.resolve("new.jar");
        Files.writeString(jar, "new-jar", StandardCharsets.UTF_8);
        return new Fixture(root, server, jar);
    }

    private ProcessResult deploy(Fixture fixture, Path runtime) throws Exception {
        java.util.ArrayList<String> args = new java.util.ArrayList<>(List.of(
                "-RepositoryRoot", fixture.root().toString(), "-ServerRoot", fixture.server().toString(),
                "-JarPath", fixture.jar().toString()));
        if (runtime != null) { args.addAll(List.of("-RuntimePath", runtime.toString())); }
        return runPowerShell(DEPLOY_SCRIPT, args.toArray(String[]::new));
    }

    private static Path onlyDirectory(Path root) throws Exception {
        try (var entries = Files.list(root)) {
            List<Path> directories = entries.filter(Files::isDirectory).toList();
            assertEquals(1, directories.size());
            return directories.getFirst();
        }
    }

    private static String sha256(Path path) throws Exception {
        return HexFormat.of().withUpperCase().formatHex(
                MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path)));
    }

    private static String read(Path path) throws Exception {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    private static ProcessResult runPowerShell(Path script, String... arguments) throws Exception {
        java.util.ArrayList<String> command = new java.util.ArrayList<>();
        command.add("powershell.exe");
        command.add("-NoProfile");
        command.add("-ExecutionPolicy");
        command.add("Bypass");
        command.add("-File");
        command.add(script.toAbsolutePath().toString());
        command.addAll(List.of(arguments));
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new ProcessResult(process.waitFor(), output);
    }

    private record Fixture(Path root, Path server, Path jar) {
    }

    private record ProcessResult(int exitCode, String output) {
    }
}
