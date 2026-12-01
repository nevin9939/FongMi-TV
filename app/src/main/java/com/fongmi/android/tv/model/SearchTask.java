package com.fongmi.android.tv.model;

import androidx.collection.ArrayMap;

import com.fongmi.android.tv.bean.Result;
import com.fongmi.android.tv.bean.Site;
import com.fongmi.android.tv.bean.Vod;
import com.github.catvod.crawler.SpiderDebug;
import com.github.catvod.utils.Trans;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.concurrent.Callable;

public class SearchTask implements Callable<Result> {

    private final SiteViewModel model;
    private final String keyword;
    private final boolean quick;
    private final String page;
    private final Site site;

    public static SearchTask create(SiteViewModel model, Site site, String keyword, boolean quick) {
        return new SearchTask(model, site, keyword, quick, "1");
    }

    public static SearchTask create(SiteViewModel model, Site site, String keyword, boolean quick, String page) {
        return new SearchTask(model, site, keyword, quick, page);
    }

    private SearchTask(SiteViewModel model, Site site, String keyword, boolean quick, String page) {
        this.keyword = Trans.t2s(keyword);
        this.model = model;
        this.quick = quick;
        this.page = page;
        this.site = site;
    }

    public Runnable run() {
        return () -> {
            try {
                Result result = call();
                String first = result.getList().isEmpty() ? "-" : result.getList().get(0).getVodName();
                com.fongmi.android.tv.App.post(() -> com.fongmi.android.tv.utils.Notify.show(site.getName() + "[" + keyword + "] " + result.getList().size() + "条 首条:" + first));
                model.search.postValue(result);
            } catch (Throwable e) {
                e.printStackTrace();
                com.fongmi.android.tv.App.post(() -> com.fongmi.android.tv.utils.Notify.show(site.getName() + " 搜索失败: " + e));
            }
        };
    }

    @Override
    public Result call() throws Exception {
        if (quick && !site.isQuickSearch()) return Result.empty();
        boolean hasPage = !page.equals("1");
        if (site.getType() == 3) {
            String searchContent = hasPage ? site.spider().searchContent(keyword, quick, page) : site.spider().searchContent(keyword, quick);
            SpiderDebug.log("search", "site=%s,keyword=%s,quick=%s,page=%s\n%s", site.getName(), keyword, quick, page, searchContent.trim());
            Result result = Result.fromJson(searchContent);
            for (Vod vod : result.getList()) vod.setSite(site);
            return result;
        } else {
            // Patch: fetch multiple pages for MacCMS-style APIs (each page returns ~20 items) so search results are complete.
            // Patch 2: some MacCMS servers require ac=detail for wd search to return complete results
            // (bare wd search may return incomplete data), while home classes need the bare URL.
            // So the app sends ac per scenario: home uses bare URL, search adds ac=detail.
            ArrayList<Vod> all = new ArrayList<>();
            HashSet<String> seen = new HashSet<>();
            for (int pg = 1; pg <= 5; pg++) {
                ArrayMap<String, String> params = new ArrayMap<>();
                params.put("wd", keyword);
                params.put("quick", String.valueOf(quick));
                params.put("extend", "");
                if (site.getType() == 1) params.put("ac", "detail");
                else if (site.getType() == 0) params.put("ac", "videolist");
                params.put("pg", String.valueOf(pg));
                String searchContent = model.call(site, params);
                SpiderDebug.log("search", "site=%s,keyword=%s,quick=%s,pg=%d", site.getName(), keyword, quick, pg);
                Result pageResult = model.resolvePics(site, Result.fromType(site.getType(), searchContent));
                if (pageResult.getList().isEmpty()) break;
                try {
                    // fallback fill: only runs when pics are still missing (server ignored ac=detail)
                    pageResult = model.fetchPic(site, pageResult);
                } catch (Throwable e) {
                    e.printStackTrace(); // keep unfilled items rather than losing the whole page
                }
                for (Vod vod : pageResult.getList()) {
                    if (seen.add(String.valueOf(vod.getVodId()))) {
                        vod.setSite(site);
                        all.add(vod);
                    }
                }
                if (pageResult.getList().size() < 20) break;
            }
            Result result = new Result();
            result.setList(all);
            com.fongmi.android.tv.App.post(() -> com.fongmi.android.tv.utils.Notify.show(site.getName() + "[" + keyword + "] " + result.getList().size() + "条"));
            return result;
        }
    }
}
