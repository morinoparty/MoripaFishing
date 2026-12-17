import xyz.jpenilla.resourcefactory.bukkit.Permission
import xyz.jpenilla.resourcefactory.paper.PaperPluginYaml

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.shadow)
    alias(libs.plugins.resource.factory)
}

dependencies {
    // Addon は公開アーティファクト (moripafishing-api) のみに依存する外部プラグイン想定。
    compileOnly(project(":api"))
    // 実行時はサーバーに導入された PacketEvents プラグインを使うため、同梱しない。
    // 使うのは API のクラスだけなので、推移的な依存 (netty など) は取得しない
    compileOnly(libs.packetevents.api) { isTransitive = false }
    compileOnly(libs.packetevents.spigot) { isTransitive = false }

    testImplementation(project(":api"))
}

// paper-plugin.yml のプラグイン名。配布する JAR のファイル名にも使う
val pluginName = "MoripaFishing-Addon-RegionView"

tasks.shadowJar {
    archiveFileName = "${pluginName}_${project.version}.jar"
}

sourceSets.main {
    resourceFactory {
        paperPluginYaml {
            name = pluginName
            version = project.version.toString()
            website = "https://fishing.plugin.morino.party"
            main = "party.morino.moripafishing.addons.regionview.RegionViewPlugin"
            apiVersion = "26.3"
            dependencies {
                server("MoripaFishing", PaperPluginYaml.Load.BEFORE, required = true)
                server("packetevents", PaperPluginYaml.Load.BEFORE, required = true)
            }
            permissions {
                register("moripafishing.addon.regionview.use") {
                    description = "Show the generation range of a fishing world with /regionview"
                    default = Permission.Default.OP
                }
            }
        }
    }
}
