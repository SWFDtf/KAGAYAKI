const plugin = `plugins {
    id 'io.github.swfdtf' version '1.5.0-SNAPSHOT'
}`;
const settings = `pluginManagement {
    repositories {
        mavenCentral()
        maven { url = 'https://central.sonatype.com/repository/maven-snapshots/' }
        gradlePluginPortal()
    }
}
rootProject.name = 'mein-spiel'`;
const pom = `<properties>
  <maven.compiler.release>21</maven.compiler.release>
</properties>
<repositories>
  <repository>
    <id>central-portal-snapshots</id>
    <url>https://central.sonatype.com/repository/maven-snapshots/</url>
    <releases><enabled>false</enabled></releases>
    <snapshots><enabled>true</enabled></snapshots>
  </repository>
</repositories>
<dependencies>
  <dependency>
    <groupId>io.github.swfdtf</groupId>
    <artifactId>kagayaki</artifactId>
    <version>1.5.0-SNAPSHOT</version>
  </dependency>
</dependencies>`;

export const systems = ['macOS', 'Linux', 'Windows'];
export const tools = ['Gradle', 'Maven', 'JAR'];

/** Dateien und Befehle je Werkzeug und System, wie in docs/how-to/use-as-library.md. */
export function quickstart(tool: string, system: string) {
  const thread = system === 'macOS' ? '-XstartOnFirstThread ' : '';
  if (tool === 'Gradle') {
    const gradlew = system === 'Windows' ? 'gradlew.bat' : './gradlew';
    return {
      files: [
        { title: 'settings.gradle', lang: 'groovy', code: settings },
        { title: 'build.gradle', lang: 'groovy', code: plugin },
      ],
      commands: `gradle wrapper\n${gradlew} createProject\n${gradlew} run\n${gradlew} runStudio`,
    };
  }
  if (tool === 'Maven') {
    return {
      files: [{ title: 'pom.xml', lang: 'xml', code: pom }],
      commands: `mvn compile exec:java -Dexec.mainClass=de.swfdtf.tools.CreateProjectCli
mvn compile exec:exec -Dexec.executable=java -Dexec.args="${thread}-cp %classpath de.swfdtf.Main --project project"
mvn compile exec:exec -Dexec.executable=java -Dexec.args="${thread}-cp %classpath de.swfdtf.Main --studio --project project"`,
    };
  }
  return {
    files: [],
    commands: `java -cp kagayaki-<Version>-all.jar de.swfdtf.tools.CreateProjectCli
java ${thread}-jar kagayaki-<Version>-all.jar --project project
java ${thread}-jar kagayaki-<Version>-all.jar --studio --project project`,
  };
}

export const hybridCode = `define mira = Character("Mira", color="#7aa2ff")

default mut = 0

label start:
    mira "Du bist also doch gekommen."
    menu:
        "Hineingehen":
            @->{
                state.set("mut", state.getInt("mut", 0) + 1);
            }<<
            jump halle
        "Umkehren":
            "Hinter dir geht das Licht aus."
            return

label halle:
    "Mut: [mut]"
    return`;

export const exportCode = `# Spiel nach build/export/ schreiben, Spieldaten als game.vpak
./gradlew exportGame -PstandaloneJar=kagayaki-standalone.jar

# Als game.jar mit umbenannten Klassen und verschlüsselten Skripttexten
./gradlew exportGame -Pexport=jar -Pobfuscate -PencryptStrings -PstandaloneJar=kagayaki-standalone.jar`;

type Text = { de: string; en: string };
const t = (de: string, en = de): Text => ({ de, en });

/** Die zehn Vorlagen aus ProjectTemplateGenerator.TemplateType. `line` ist jeweils die erste Zeile Text im Spiel. */
export const templates: { name: string; title: Text; text: Text; who: string; line: string; tags: Text[]; nvl?: boolean }[] = [
  {
    name: 'STARTER',
    title: t('Starter-Visual-Novel', 'Starter visual novel'),
    text: t('Zwei Szenen, eine Entscheidung und eine Figur aus Ebenen mit Mimik.', 'Two scenes, one choice and a layered character with facial expressions.'),
    who: 'Lena',
    line: 'Willkommen in der ersten Beispielszene, Kaito.',
    tags: [t('2D'), t('Figur aus Ebenen', 'Layered sprite'), t('Übersetzung', 'Translation')],
  },
  {
    name: 'MINIMAL',
    title: t('Minimales Projekt', 'Minimal project'),
    text: t('Ein Label und eine Dialogzeile. Für alle, die alles selbst schreiben.', 'One label and one line of dialogue, for people who write everything themselves.'),
    who: 'KAGAYAKI',
    line: 'Minimal-Projekt bereit. Ergänze weitere Labels, Sprites und UI-Screens.',
    tags: [t('2D'), t('Leer', 'Blank')],
  },
  {
    name: 'FULL_DEMO',
    title: t('Vollständige Demo', 'Full demo'),
    text: t('Der Starter und dazu eine Arena mit Laufen, Springen und einem Ziel.', 'The starter plus an arena with walking, jumping and a goal.'),
    who: 'Lena',
    line: 'Willkommen in der ersten Beispielszene, Kaito.',
    tags: [t('2D'), t('Physik', 'Physics'), t('Eigene Menüs', 'Custom menus')],
  },
  {
    name: 'TUTORIAL_5_MIN',
    title: t('Fünf-Minuten-Tutorial', 'Five-minute tutorial'),
    text: t('Die wichtigsten Befehle nacheinander, kurz erklärt im Spiel.', 'The most important commands one after another, explained in the game.'),
    who: 'Tutor',
    line: 'Schritt 1: say, show & move in Aktion!',
    tags: [t('2D'), t('Einstieg', 'Beginner')],
  },
  {
    name: 'NVL_LITERARY',
    title: t('Literarischer NVL-Roman', 'Literary NVL novel'),
    text: t('Text auf dem ganzen Bildschirm, Absatz für Absatz.', 'Full-screen text, paragraph by paragraph.'),
    who: 'Erzähler',
    line: 'Kapitel I — Epigraph: Der Spiegel kennt keine Eile.',
    tags: [t('2D'), t('Viel Text', 'Text-heavy')], nvl: true,
  },
  {
    name: 'SANDBOX_2D_LAB',
    title: t('2D-Sandbox-Labor', '2D sandbox lab'),
    text: t('Eine leere Fläche, um Tempo, Schwerkraft und Sprungkraft zu testen.', 'An empty area for testing speed, gravity and jump strength.'),
    who: 'Labor',
    line: 'Willkommen im 2D-Sandbox-Labor! Teste WASD und Physik frei.',
    tags: [t('2D'), t('Physik', 'Physics')],
  },
  {
    name: 'ACTION_ADVENTURE_2D',
    title: t('2D-Action-Adventure', '2D action adventure'),
    text: t('Finde den Schlüssel, sprich mit dem Wächter und öffne das Tor.', 'Find the key, talk to the guardian and open the gate.'),
    who: 'Aria',
    line: 'Finde den goldenen Schlüssel auf der Plattform, sprich mit dem Wächter und öffne das Tor!',
    tags: [t('2D'), t('Springen', 'Jumping'), t('Rätsel', 'Puzzle')],
  },
  {
    name: 'TOP_DOWN_RPG',
    title: t('Top-Down-RPG', 'Top-down RPG'),
    text: t('Ein Dorf und ein Gewölbe mit drei Figuren, Quest und Inventar.', 'A village and a vault with three characters, a quest and an inventory.'),
    who: 'Mira',
    line: 'Ich sollte mit dem Dorfältesten sprechen. I öffnet das Inventar, J das Quest-Log.',
    tags: [t('2D'), t('Quest'), t('Inventar', 'Inventory')],
  },
  {
    name: 'HYBRID_3D_EXPLORATION',
    title: t('3D-Erkundung', '3D exploration'),
    text: t('Eine begehbare 3D-Halle mit Dialog und Wechsel in die 2D-Ansicht.', 'A walkable 3D hall with dialogue and a switch to 2D.'),
    who: 'Kira',
    line: 'Willkommen in der hybriden 3D-Astral-Halle! Nutze WASD3D zur Erkundung.',
    tags: [t('3D'), t('Begehbar', 'Walkable')],
  },
  {
    name: 'HYBRID_3D_MYSTERY',
    title: t('3D-Mystery-Verhör', '3D mystery'),
    text: t('Ein Tatort in 3D: Untersuche Hinweise oder befrage in 2D.', 'A crime scene in 3D: examine clues or question people in 2D.'),
    who: 'Kira',
    line: 'Ein rätselhafter Schatten umgibt diesen Pfeiler. Verhör oder Erkundung?',
    tags: [t('3D'), t('Hinweise', 'Clues')],
  },
];
