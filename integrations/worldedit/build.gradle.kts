import xyz.jpenilla.resourcefactory.bukkit.Permission
import xyz.jpenilla.resourcefactory.paper.PaperPluginYaml

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.shadow)
    alias(libs.plugins.resource.factory)
}

dependencies {
    // コアの公開 API。実行時は導入済みのコア本体のクラスを使うため、同梱しない。
    compileOnly(project(":api"))
    // 実行時はサーバーに導入された WorldEdit を使うため、同梱しない。推移的な依存は使わない
    compileOnly(libs.worldedit.core) { isTransitive = false }
    compileOnly(libs.worldedit.bukkit) { isTransitive = false }

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kaml)

    testImplementation(project(":api"))
}

// paper-plugin.yml のプラグイン名。配布する JAR のファイル名にも使う
val pluginName = "MoripaFishing-Integration-WorldEdit"

tasks.shadowJar {
    archiveFileName = "${pluginName}_${project.version}.jar"
}

sourceSets.main {
    resourceFactory {
        paperPluginYaml {
            name = pluginName
            version = project.version.toString()
            website = "https://fishing.plugin.morino.party"
            main = "party.morino.moripafishing.integrations.worldedit.MoripaFishingWorldEditPlugin"
            apiVersion = "26.3"
            dependencies {
                server("MoripaFishing", PaperPluginYaml.Load.BEFORE, required = true)
                server("WorldEdit", PaperPluginYaml.Load.BEFORE, required = true)
            }
            permissions {
                register("moripafishing.integration.worldedit.create") {
                    description = "Create a fishing world from a WorldEdit selection with /regionworld create"
                    default = Permission.Default.OP
                }
            }
        }
    }
}
