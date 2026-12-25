import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.intellij.platform.gradle.extensions.IntelliJPlatformExtension

plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.20.1"
    id("org.jetbrains.grammarkit") version "2022.3.2.2"
}

group = "de.swfdtf.vjava"
version = "1.1.0"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

// Offline-Tests: -Pvjava.localTestFramework nimmt lib/testFramework.jar aus der IDE-Distribution statt des
// Maven-Artefakts com.jetbrains.intellij.platform:test-framework (das sonst heruntergeladen werden muss) und die
// JUnit-4-Jars aus -Pvjava.localJunit4=<junit-4.13.2.jar>:<hamcrest-core-1.3.jar> statt junit:junit:4.13.2.
val localTestFramework = providers.gradleProperty("vjava.localTestFramework").isPresent
val localJunit4 = providers.gradleProperty("vjava.localJunit4").orElse("")

dependencies {
    intellijPlatform {
        // Target IntelliJ IDEA Community 2024.3+
        intellijIdeaCommunity("2024.3")
        // Java plugin for Language Injection (JavaLanguage.INSTANCE)
        bundledPlugin("com.intellij.java")
        if (!localTestFramework) {
            testFramework(TestFrameworkType.Platform)
        }
    }
    if (localTestFramework) {
        testImplementation(files(provider {
            val lib = project.extensions.getByType<IntelliJPlatformExtension>().platformPath.resolve("lib")
            listOf(lib.resolve("testFramework.jar").toFile())
        }))
        testImplementation(files(provider { localJunit4.get().split(":").filter { it.isNotBlank() } }))
    } else {
        testImplementation("junit:junit:4.13.2")
    }
}

intellijPlatform {
    pluginConfiguration {
        name = "vjava Language Support"
        version = "1.1.0"
        ideaVersion {
            sinceBuild = "243"
            // untilBuild not set → no upper bound restriction
        }
    }
    publishing {
        // token = providers.gradleProperty("publishToken")
    }
    signing {
        // Configure signing if needed
    }
}

// JFlex lexer generation task (via org.jetbrains.grammarkit)
tasks.generateLexer {
    sourceFile.set(file("src/main/flex/VJavaLexer.flex"))
    targetOutputDir.set(file("src/main/gen/de/swfdtf/vjava/plugin/lang"))
    purgeOldFiles.set(true)
}

// Alternative: use jflex plugin approach manually
// We'll include the generated lexer in the src/main/gen source set
// #5281/#5284: LSP-Token-Index und vjfmt-Formatter der Engine werden unverändert aus deren Quellen mitübersetzt
// (reine JDK-Klassen), damit IDE, LSP und CLI dieselbe Implementierung nutzen.
val engineSources = tasks.register<Sync>("engineSources") {
    from("../src/main/java") {
        include("de/swfdtf/lsp/FileTokenIndex.java")
        listOf("GreenElement", "GreenNode", "GreenNodeCache", "GreenToken", "SyntaxElement", "SyntaxNode",
                "SyntaxToken", "VJavaCstNodes", "VJavaCstParser", "VJavaSyntaxKind", "VJavaSyntaxTree",
                "DialogueMarkupParser", "DialogueBeatTokenizer", "CodexLinkTokenizer", "DocCommentParser",
                "ModalLexer")
                .forEach { include("de/swfdtf/parser/$it.java") }
        include("de/swfdtf/tools/VJavaFormatter.java", "de/swfdtf/tools/FormatterConfig.java")
    }
    into(layout.buildDirectory.dir("engine-src"))
}

val packageVsCodeVsix = tasks.register<Zip>("packageVsCodeVsix") {
    group = "distribution"
    description = "Packages the VS Code / Cursor / VSCodium extension (.vsix)"
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    archiveFileName.set("vjava-vscode-${project.version}.vsix")
    from("multi-ide/vscode") {
        include("[Content_Types].xml", "extension.vsixmanifest")
    }
    from("multi-ide/vscode") {
        exclude("[Content_Types].xml", "extension.vsixmanifest")
        into("extension")
    }
    from("multi-ide/shared/vjava.tmLanguage.json") {
        into("extension/syntaxes")
    }
    from("src/main/resources/icons/vjava_file.svg") {
        into("extension/icons")
    }
}

val packageTextMateBundle = tasks.register<Zip>("packageTextMateBundle") {
    group = "distribution"
    description = "Packages the universal TextMate bundle (Sublime, Eclipse TM4E, JetBrains Fleet/CLion/PyCharm)"
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    archiveFileName.set("vjava-textmate-bundle-${project.version}.zip")
    from("multi-ide/textmate") {
        into("vjava.tmbundle")
    }
    from("multi-ide/shared/vjava.tmLanguage.json") {
        into("vjava.tmbundle/Syntaxes")
    }
}

val packageTreeSitterNeovim = tasks.register<Zip>("packageTreeSitterNeovim") {
    group = "distribution"
    description = "Packages the Tree-sitter grammar & Neovim LSP/Query integration"
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    archiveFileName.set("vjava-neovim-treesitter-${project.version}.zip")
    from("multi-ide/tree-sitter") {
        into("tree-sitter-vjava")
    }
    from("multi-ide/neovim") {
        into("neovim-vjava")
    }
}

val prepareVsCodeDev = tasks.register<Sync>("prepareVsCodeDev") {
    group = "distribution"
    description = "Assembles an unpacked VS Code extension directory for direct --extensionDevelopmentPath launch"
    into(layout.buildDirectory.dir("vscode-dev"))
    from("multi-ide/vscode") {
        exclude("[Content_Types].xml", "extension.vsixmanifest")
    }
    from("multi-ide/shared/vjava.tmLanguage.json") {
        into("syntaxes")
    }
    from("src/main/resources/icons/vjava_file.svg") {
        into("icons")
    }
}

tasks.register("packageMultiIde") {
    group = "distribution"
    description = "Builds all Multi-IDE packages (VS Code .vsix, TextMate bundle, Tree-sitter + Neovim)"
    dependsOn(packageVsCodeVsix, packageTextMateBundle, packageTreeSitterNeovim, prepareVsCodeDev)
}

tasks.named<org.jetbrains.intellij.platform.gradle.tasks.RunIdeTask>("runIde") {
    providers.gradleProperty("vjava.openProject").orNull?.let { projectArg ->
        val resolved = file(projectArg).let { if (it.exists()) it else file("../$projectArg") }
        args(resolved.absolutePath)
    }
}

sourceSets {
    main {
        java {
            srcDir("src/main/gen")
            srcDir(engineSources)
        }
    }
}

// Nur für Tests: die übersetzte Engine (LSP-Server, vjfmt-CLI, Spielstart) als Vergleichsmaßstab.
// Voraussetzung: './gradlew compileJava' im Hauptprojekt.
dependencies {
    testImplementation(files("../build/classes/java/main", "../build/resources/main"))
}

tasks.compileJava {
    dependsOn(tasks.generateLexer)
    sourceCompatibility = "21"
    targetCompatibility = "21"
}

tasks.test {
    useJUnit()
    systemProperty("kagayaki.root", file("..").absolutePath)
    providers.gradleProperty("vjava.engineRuntime").orNull?.let { systemProperty("kagayaki.runtime", it) }
}
