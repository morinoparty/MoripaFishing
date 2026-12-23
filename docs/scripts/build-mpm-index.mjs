/**
 * mpm のリポジトリインデックス（index.json）を生成する。
 *
 * Core の定義 `docs/mpm/plugins/*.json` と、`addons/` ・ `integrations/` の各モジュールの build.gradle.kts から作った定義を
 * 1枚のバンドルに束ね、`docs/public/mpm/paper/index.json`（生成物・gitignore）として書き出す。
 *
 * 中央リポジトリ（repo.mpm.nikomaru.dev）の children.json がこのファイルのURLを指しており、
 * mpm（クライアント）が中央の index.json からリンクをたどってここを読む。
 * MoripaFishing 本体（core）と addon・integration の定義はすべてここに置く。中央側には定義を持たない。
 *
 * addon や integration は `val pluginName = "..."` と paper-plugin.yml の必須依存 (`server(..., required = true)`) から
 * 自動で定義されるため、追加してもここや中央リポジトリ側の変更は不要。
 *
 * 形式の仕様: https://mpm.plugin.morino.party/docs/repository/graph
 */

import { existsSync, mkdirSync, readFileSync, readdirSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const docsDir = join(dirname(fileURLToPath(import.meta.url)), "..");
const rootDir = join(docsDir, "..");
const moduleGroups = ["addons", "integrations"];
const sourceDir = join(docsDir, "mpm", "plugins");
const outputFile = join(docsDir, "public", "mpm", "paper", "index.json");

// 中央が children.json の allowedSources で許可している配布元（指定がある場合）。
// ここを外れた定義は配信してもクライアント側で捨てられるので、
// 気付かないまま公開しないよう手元でも検証する。
const ALLOWED_SOURCES = ["github:morinoparty/MoripaFishing"];

// プラグイン名として mpm が受け付ける文字
const PLUGIN_NAME_PATTERN = /^[A-Za-z0-9_-]+$/;

const VERSION_PATTERN = "(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)";

// モジュールの jar は Core と同じリリースに <プラグイン名>_<バージョン>.jar として含まれるため、バージョンも Core に合わせる
function moduleDefinition(buildFile) {
    const script = readFileSync(join(rootDir, buildFile), "utf-8");
    const name = script.match(/^val pluginName = "([^"]+)"$/m)?.[1];
    if (!name) throw new Error(`${buildFile}: val pluginName = "..." が見つかりません`);
    const dependencies = [...script.matchAll(/^\s*server\("([^"]+)"[^)]*required = true\)/gm)].map((match) => match[1]);
    return {
        id: name,
        source: "https://github.com/morinoparty/MoripaFishing",
        repositories: [
            {
                type: "github",
                id: "morinoparty/MoripaFishing",
                fileNameRegex: `^${name}_.+\\.jar$`,
                versionModifier: VERSION_PATTERN,
                latest: { useUpstreamLabel: true, versionModifier: VERSION_PATTERN },
                beta: { useUpstreamLabel: true },
            },
        ],
        dependencies,
        defaultVersion: "sync:MoripaFishing",
    };
}

const definitions = [
    ...readdirSync(sourceDir)
        .filter((file) => file.endsWith(".json"))
        .sort()
        .map((file) => ({
            file,
            name: file.replace(/\.json$/, ""),
            definition: JSON.parse(readFileSync(join(sourceDir, file), "utf-8")),
        })),
    ...moduleGroups
        .flatMap((group) => readdirSync(join(rootDir, group)).map((module) => `${group}/${module}/build.gradle.kts`))
        // プラグインとして配布しないモジュール (SPI だけの integrations/<name>-api など) は対象外
        .filter(
            (file) =>
                existsSync(join(rootDir, file)) &&
                readFileSync(join(rootDir, file), "utf-8").includes("paperPluginYaml"),
        )
        .sort()
        .map((file) => {
            const definition = moduleDefinition(file);
            return { file, name: definition.id, definition };
        }),
];

const plugins = {};
const errors = [];

for (const { file, name, definition } of definitions) {
    if (name in plugins) {
        errors.push(`${file}: ${name} の定義が重複しています`);
        continue;
    }
    // ファイル名と id の不一致はクライアント側で破棄されるため、ここで落とす
    if (definition.id !== name) {
        errors.push(`${file}: id (${definition.id}) がファイル名と一致しません`);
        continue;
    }
    if (!PLUGIN_NAME_PATTERN.test(name)) {
        errors.push(`${file}: プラグイン名に使えない文字が含まれています`);
        continue;
    }
    if (!Array.isArray(definition.repositories) || definition.repositories.length === 0) {
        errors.push(`${file}: repositories が空です`);
        continue;
    }

    // 配布元が中央の許可リストに収まっているかを検証する
    for (const repository of definition.repositories) {
        const actual = `${repository.type}:${repository.id}`.toLowerCase();
        const allowed = ALLOWED_SOURCES.some((source) => source.toLowerCase() === actual);
        if (!allowed) {
            errors.push(`${file}: 許可されていない配布元です (${actual})`);
        }
    }

    // クライアント側で落とされるフィールドは、ここでも出力しない。
    // $schema は手元のIDE補完用なので公開バンドルには含めない。
    const { $schema: _schema, ...rest } = definition;
    rest.repositories = rest.repositories.map((repository) => {
        const { downloadUrl: _downloadUrl, fileNameTemplate: _fileNameTemplate, ...repositoryRest } = repository;
        return repositoryRest;
    });

    plugins[name] = rest;
}

if (errors.length > 0) {
    for (const error of errors) {
        console.error(`✗ ${error}`);
    }
    process.exit(1);
}

const index = {
    $schema: "https://repo.mpm.nikomaru.dev/schema/repository-index/v1.json",
    schemaVersion: 1,
    name: "moripa:fishing",
    generated: new Date().toISOString(),
    plugins,
    // さらに下流のリポジトリへリンクする場合はここに { index: "https://.../index.json" } を足す
    children: [],
};

mkdirSync(dirname(outputFile), { recursive: true });
writeFileSync(outputFile, `${JSON.stringify(index, null, 2)}\n`);

console.log(`✓ Generated mpm index with ${Object.keys(plugins).length} plugins`);
