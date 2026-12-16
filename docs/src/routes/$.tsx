import { createFileRoute, notFound } from "@tanstack/react-router";
import { useFumadocsLoader } from "fumadocs-core/source/client";
import { DocsLayout } from "fumadocs-ui/layouts/docs";
import { DocsBody, DocsDescription, DocsPage, DocsTitle } from "fumadocs-ui/layouts/docs/page";
import { Suspense, use } from "react";

import { useMDXComponents } from "@/components/mdx";
import { loadDocsIndex } from "@/lib/docs-index";
import { baseOptions } from "@/lib/layout.shared";
import { appName } from "@/lib/shared";
import { docs } from "@/lib/source";

// ドキュメントはサイトのルート (BASE_PATH 直下) に置く。トップページは空の splat (index.mdx) になる
// /api/search.json・/llms.txt・/404 などの個別のルートは、TanStack Router のルートの順位付けによりこの splat より優先される
// 静的サイトとして配信するため、サーバー関数は使わない
// ローダーはサーバー (プリレンダー) とブラウザの両方で動く。ページの一覧とツリーはブラウザの source から読めないため、
// 索引 (api/docs.json) から引き、MDX の本文だけを fumadocs-mdx/macro のコレクションから読み込む
export const Route = createFileRoute("/$")({
    component: Page,
    loader: async ({ params }) => {
        const slugs = params._splat?.split("/").filter((v) => v.length > 0) ?? [];
        const index = await loadDocsIndex();
        const page = index.pages[slugs.join("/")];
        if (!page) throw notFound();

        await docs.getPage(page.path)?.preload();
        return { ...page, tree: index.tree };
    },
    head: ({ loaderData }) => ({
        meta: loaderData
            ? [
                  { title: `${loaderData.title} | ${appName}` },
                  ...(loaderData.description ? [{ name: "description", content: loaderData.description }] : []),
              ]
            : [],
    }),
});

function Content({ path }: { path: string }) {
    const page = docs.getPage(path);
    if (!page) throw new Error(`unknown page: ${path}`);

    const { toc } = use(page.load());
    const MDX = page.body;

    return (
        <DocsPage toc={toc} tableOfContent={{ style: "clerk" }}>
            <DocsTitle>{page.title}</DocsTitle>
            <DocsDescription>{page.description}</DocsDescription>
            <DocsBody>
                <MDX components={useMDXComponents()} />
            </DocsBody>
        </DocsPage>
    );
}

function Page() {
    const { path, tree } = useFumadocsLoader(Route.useLoaderData());

    return (
        <DocsLayout {...baseOptions()} tree={tree}>
            <Suspense>
                <Content path={path} />
            </Suspense>
        </DocsLayout>
    );
}
