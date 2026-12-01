package com.fongmi.android.tv.bean;

import android.os.Parcel;
import android.os.Parcelable;
import android.text.Html;
import android.text.TextUtils;
import android.view.View;

import androidx.annotation.Nullable;

import com.fongmi.android.tv.App;
import com.fongmi.android.tv.impl.Diffable;
import com.fongmi.android.tv.utils.Sniffer;
import com.fongmi.android.tv.utils.Util;
import com.github.catvod.utils.Trans;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;

import org.simpleframework.xml.Element;
import org.simpleframework.xml.ElementList;
import org.simpleframework.xml.Path;
import org.simpleframework.xml.Root;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Root(strict = false)
public class Vod implements Parcelable, Diffable<Vod> {

    @Element(name = "id", required = false)
    @SerializedName("vod_id")
    private String vodId;

    @Element(name = "name", required = false)
    @SerializedName("vod_name")
    private String vodName;

    @Element(name = "type", required = false)
    @SerializedName("type_name")
    private String typeName;

    @Element(name = "pic", required = false)
    @SerializedName("vod_pic")
    private String vodPic;

    @Element(name = "note", required = false)
    @SerializedName("vod_remarks")
    private String vodRemarks;

    @Element(name = "year", required = false)
    @SerializedName("vod_year")
    private String vodYear;

    @Element(name = "area", required = false)
    @SerializedName("vod_area")
    private String vodArea;

    @Element(name = "director", required = false)
    @SerializedName("vod_director")
    private String vodDirector;

    @Element(name = "actor", required = false)
    @SerializedName("vod_actor")
    private String vodActor;

    @Element(name = "des", required = false)
    @SerializedName("vod_content")
    private String vodContent;

    @SerializedName("vod_play_from")
    private String vodPlayFrom;

    @SerializedName("vod_play_url")
    private String vodPlayUrl;

    @SerializedName("vod_wallpaper")
    private String vodWallpaper;

    @SerializedName("vod_tag")
    private String vodTag;

    @SerializedName("action")
    private String action;

    @SerializedName("cate")
    private Cate cate;

    @SerializedName("style")
    private Style style;

    @SerializedName("land")
    private int land;

    @SerializedName("circle")
    private int circle;

    @SerializedName("ratio")
    private float ratio;

    @Path("dl")
    @ElementList(entry = "dd", required = false, inline = true)
    private List<Flag> vodFlags;

    private Site site;

    public static List<Vod> arrayFrom(String str) {
        Type listType = new TypeToken<List<Vod>>() {}.getType();
        List<Vod> items = App.gson().fromJson(str, listType);
        return items == null ? Collections.emptyList() : items;
    }

    public Vod() {
    }

    public String getVodId() {
        return TextUtils.isEmpty(vodId) ? "" : vodId.trim();
    }

    public void setVodId(String vodId) {
        this.vodId = vodId;
    }

    public String getVodName() {
        // Patch: Html.fromHtml(String,int) requires API 24; use the legacy single-arg form (equivalent behavior) for Android 6.0
        return TextUtils.isEmpty(vodName) ? "" : Html.fromHtml(vodName).toString().trim();
    }

    public void setVodName(String vodName) {
        this.vodName = vodName;
    }

    public String getTypeName() {
        return TextUtils.isEmpty(typeName) ? "" : typeName.trim();
    }

    public String getVodPic() {
        return TextUtils.isEmpty(vodPic) ? "" : vodPic.trim();
    }

    public void setVodPic(String vodPic) {
        this.vodPic = vodPic;
    }

    public String getVodRemarks() {
        return TextUtils.isEmpty(vodRemarks) ? "" : vodRemarks.trim();
    }

    public String getVodYear() {
        return TextUtils.isEmpty(vodYear) ? "" : vodYear.trim();
    }

    public String getVodArea() {
        return TextUtils.isEmpty(vodArea) ? "" : vodArea.trim();
    }

    public String getVodDirector() {
        return TextUtils.isEmpty(vodDirector) ? "" : vodDirector.trim();
    }

    public void setVodDirector(String vodDirector) {
        this.vodDirector = vodDirector;
    }

    public String getVodActor() {
        return TextUtils.isEmpty(vodActor) ? "" : vodActor.trim();
    }

    public String getVodContent() {
        return TextUtils.isEmpty(vodContent) ? "" : Util.clean(vodContent);
    }

    public void setVodContent(String vodContent) {
        this.vodContent = vodContent;
    }

    public String getVodPlayFrom() {
        return TextUtils.isEmpty(vodPlayFrom) ? "" : vodPlayFrom;
    }

    public String getVodPlayUrl() {
        return TextUtils.isEmpty(vodPlayUrl) ? "" : vodPlayUrl;
    }

    public String getVodWallpaper() {
        return TextUtils.isEmpty(vodWallpaper) ? "" : vodWallpaper;
    }

    public String getVodTag() {
        return TextUtils.isEmpty(vodTag) ? "" : vodTag;
    }

    public String getAction() {
        return TextUtils.isEmpty(action) ? "" : action;
    }

    public Cate getCate() {
        return cate;
    }

    public Style getStyle() {
        return style != null ? style : Style.get(getLand(), getCircle(), getRatio());
    }

    public int getLand() {
        return land;
    }

    public int getCircle() {
        return circle;
    }

    public float getRatio() {
        return ratio;
    }

    public List<Flag> getVodFlags() {
        return vodFlags = vodFlags == null ? new ArrayList<>() : vodFlags;
    }

    public void setVodFlags(List<Flag> vodFlags) {
        this.vodFlags = vodFlags;
    }

    public Site getSite() {
        return site;
    }

    public void setSite(Site site) {
        this.site = site;
    }

    public String getSiteName() {
        return getSite() == null ? "" : getSite().getName();
    }

    public String getSiteKey() {
        return getSite() == null ? "" : getSite().getKey();
    }

    public int getSiteVisible() {
        return getSite() == null ? View.GONE : View.VISIBLE;
    }

    public int getYearVisible() {
        return getSite() != null || getVodYear().length() < 4 ? View.GONE : View.VISIBLE;
    }

    public int getNameVisible() {
        return getVodName().isEmpty() ? View.GONE : View.VISIBLE;
    }

    public int getRemarkVisible() {
        return getVodRemarks().isEmpty() ? View.GONE : View.VISIBLE;
    }

    public boolean isFolder() {
        return "folder".equals(getVodTag()) || getCate() != null;
    }

    public boolean isAction() {
        return !getAction().isEmpty();
    }

    public Style getStyle(Style style) {
        return getStyle() != null ? getStyle() : style != null ? style : Style.rect();
    }

    public String getVodPic(String pic) {
        if (getVodPic().isEmpty()) setVodPic(pic);
        return getVodPic();
    }

    public String getVodName(String name) {
        if (getVodName().isEmpty()) setVodName(name);
        return getVodName();
    }

    public Vod trans() {
        if (Trans.pass()) return this;
        this.vodName = Trans.s2t(vodName);
        this.vodArea = Trans.s2t(vodArea);
        this.typeName = Trans.s2t(typeName);
        this.vodRemarks = Trans.s2t(vodRemarks);
        if (vodActor != null) this.vodActor = Sniffer.CLICKER.matcher(vodActor).find() ? vodActor : Trans.s2t(vodActor);
        if (vodContent != null) this.vodContent = Sniffer.CLICKER.matcher(vodContent).find() ? vodContent : Trans.s2t(vodContent);
        if (vodDirector != null) this.vodDirector = Sniffer.CLICKER.matcher(vodDirector).find() ? vodDirector : Trans.s2t(vodDirector);
        return this;
    }

    // Patch: blocked play-source codes (poisoned/hijacked content). Empty for now —
    // mym3u8 (猫眼资源) was released from the static blocklist to test the runtime
    // duration-based detection in VideoActivity (it should auto-remove the 21s porn loop).
    private static final Set<String> BLOCKED_FROM = new HashSet<>();

    public void setVodFlags() {
        String[] playFlags = getVodPlayFrom().split("\\$\\$\\$");
        String[] playUrls = getVodPlayUrl().split("\\$\\$\\$");
        for (int i = 0; i < playFlags.length; i++) {
            if (playFlags[i].isEmpty() || i >= playUrls.length) continue;
            if (BLOCKED_FROM.contains(playFlags[i].trim().toLowerCase())) continue;
            Flag item = Flag.create(friendlyName(playFlags[i].trim()));
            item.createEpisode(playUrls[i]);
            getVodFlags().add(item);
        }
        for (Flag item : getVodFlags()) {
            if (item.getUrls() == null) continue;
            item.createEpisode(item.getUrls());
        }
    }

    // Patch: MacCMS provide APIs return raw play-source codes (e.g. "1080zyk", "mtm3u8") without friendly
    // names. Priority: industry-common name (COMMON_NAMES) > site-official name from feikuai.in
    // playerconfig.js (OFFICIAL_NAMES) > backup common codes > show raw code as-is.
    private static final Map<String, String> COMMON_NAMES = new HashMap<>();
    private static final Map<String, String> OFFICIAL_NAMES = new HashMap<>();
    private static final Map<String, String> PLAY_FROM_NAMES = new HashMap<>();

    static {
        // ===== 1. 行业通用名称（优先级最高）=====
        COMMON_NAMES.put("ffm3u8", "非凡");
        COMMON_NAMES.put("bfzym3u8", "暴风");
        COMMON_NAMES.put("rym3u8", "如意");
        COMMON_NAMES.put("1080zyk", "1080资源");
        COMMON_NAMES.put("1080zy", "1080资源");
        COMMON_NAMES.put("dyttm3u8", "电影天堂");
        COMMON_NAMES.put("wsym3u8", "无水印");
        COMMON_NAMES.put("lzm3u8", "量子资源");
        COMMON_NAMES.put("hnm3u8", "红牛资源");
        COMMON_NAMES.put("jsm3u8", "极速资源");
        COMMON_NAMES.put("tkm3u8", "天空资源");
        COMMON_NAMES.put("zuidam3u8", "最大资源");
        COMMON_NAMES.put("ukm3u8", "U酷资源");
        COMMON_NAMES.put("dbm3u8", "DB资源");
        COMMON_NAMES.put("gsm3u8", "光速资源");
        COMMON_NAMES.put("jinyingm3u8", "金鹰资源");
        COMMON_NAMES.put("sdm3u8", "闪电资源");
        COMMON_NAMES.put("ruyi", "如意资源");
        COMMON_NAMES.put("mtm3u8", "茅台资源");
        COMMON_NAMES.put("modum3u8", "魔都资源");
        COMMON_NAMES.put("mym3u8", "猫眼资源");
        COMMON_NAMES.put("wjm3u8", "无尽资源");
        COMMON_NAMES.put("ikm3u8", "ikun资源");
        COMMON_NAMES.put("xlm3u8", "新浪资源");
        COMMON_NAMES.put("okm3u8", "OK资源");
        COMMON_NAMES.put("tpm3u8", "淘片资源");
        COMMON_NAMES.put("heimuer", "黑木耳资源");
        COMMON_NAMES.put("hhm3u8", "火狐资源");
        COMMON_NAMES.put("mzm3u8", "魔爪资源");
        COMMON_NAMES.put("wwm3u8", "旺旺资源");
        COMMON_NAMES.put("snm3u8", "索尼资源");
        COMMON_NAMES.put("subm3u8", "速播资源");
        COMMON_NAMES.put("360zy", "360资源");
        COMMON_NAMES.put("wolong", "卧龙资源");
        COMMON_NAMES.put("hym3u8", "虎牙资源");
        COMMON_NAMES.put("hw8", "HW资源");
        COMMON_NAMES.put("feikuaitv", "超清");
        COMMON_NAMES.put("mgtv", "芒果视频");
        COMMON_NAMES.put("pptv", "PPTV视频");
        COMMON_NAMES.put("letv", "乐视视频");
        COMMON_NAMES.put("sohu", "搜狐视频");
        COMMON_NAMES.put("qiyi", "奇艺视频");
        COMMON_NAMES.put("youku", "优酷视频");
        COMMON_NAMES.put("qq", "腾讯视频");
        COMMON_NAMES.put("bilibili", "哔哩哔哩");

        // ===== 2. feikuai.in 官方映射（playerconfig.js，通用表没有时兜底）=====
        OFFICIAL_NAMES.put("wjwsym3u8", "无尽③");
        OFFICIAL_NAMES.put("jlm3u8", "jlm3u8播放器");
        OFFICIAL_NAMES.put("xiguam3u8", "xiguam3u8播放器");
        OFFICIAL_NAMES.put("ytm3u8", "ytm3u8播放器");
        OFFICIAL_NAMES.put("dplayer", "DPlayer-H5播放器");
        OFFICIAL_NAMES.put("videojs", "videojs-H5播放器");
        OFFICIAL_NAMES.put("iframe", "iframe外链数据");
        OFFICIAL_NAMES.put("link", "外链数据");
        OFFICIAL_NAMES.put("swf", "Flash文件");
        OFFICIAL_NAMES.put("flv", "Flv文件");
        OFFICIAL_NAMES.put("IPTVm3u8", "电视直播");

        // ===== 3. 备用映射：其他常见采集站（官方表没有的码）=====
        PLAY_FROM_NAMES.put("mtyun", "茅台云");
        PLAY_FROM_NAMES.put("kcm3u8", "快车");
        PLAY_FROM_NAMES.put("360m3u8", "360");
        PLAY_FROM_NAMES.put("nnm3u8", "牛牛");
        PLAY_FROM_NAMES.put("yym3u8", "鸭鸭");
        PLAY_FROM_NAMES.put("bdm3u8", "百度");
        PLAY_FROM_NAMES.put("kyun", "快云");
    }

    private static String friendlyName(String code) {
        String name = COMMON_NAMES.containsKey(code) ? COMMON_NAMES.get(code)
                : COMMON_NAMES.containsKey(code.toLowerCase()) ? COMMON_NAMES.get(code.toLowerCase())
                : OFFICIAL_NAMES.containsKey(code) ? OFFICIAL_NAMES.get(code)
                : OFFICIAL_NAMES.containsKey(code.toLowerCase()) ? OFFICIAL_NAMES.get(code.toLowerCase())
                : PLAY_FROM_NAMES.containsKey(code) ? PLAY_FROM_NAMES.get(code)
                : PLAY_FROM_NAMES.get(code.toLowerCase());
        return name != null ? name : code;
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Vod it)) return false;
        return !getVodId().isEmpty() && !it.getVodId().isEmpty() ? getVodId().equals(it.getVodId()) : getVodName().equals(it.getVodName());
    }

    @Override
    public int hashCode() {
        return !getVodId().isEmpty() ? getVodId().hashCode() : getVodName().hashCode();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(this.vodId);
        dest.writeString(this.vodName);
        dest.writeString(this.typeName);
        dest.writeString(this.vodPic);
        dest.writeString(this.vodRemarks);
        dest.writeString(this.vodYear);
        dest.writeString(this.vodArea);
        dest.writeString(this.vodDirector);
        dest.writeString(this.vodActor);
        dest.writeString(this.vodContent);
        dest.writeString(this.vodPlayFrom);
        dest.writeString(this.vodPlayUrl);
        dest.writeString(this.vodTag);
        dest.writeString(this.action);
        dest.writeInt(this.land);
        dest.writeInt(this.circle);
        dest.writeFloat(this.ratio);
        dest.writeParcelable(this.cate, flags);
        dest.writeParcelable(this.style, flags);
        dest.writeTypedList(this.vodFlags);
        dest.writeParcelable(this.site, flags);
    }

    protected Vod(Parcel in) {
        this.vodId = in.readString();
        this.vodName = in.readString();
        this.typeName = in.readString();
        this.vodPic = in.readString();
        this.vodRemarks = in.readString();
        this.vodYear = in.readString();
        this.vodArea = in.readString();
        this.vodDirector = in.readString();
        this.vodActor = in.readString();
        this.vodContent = in.readString();
        this.vodPlayFrom = in.readString();
        this.vodPlayUrl = in.readString();
        this.vodTag = in.readString();
        this.action = in.readString();
        this.land = in.readInt();
        this.circle = in.readInt();
        this.ratio = in.readFloat();
        this.cate = in.readParcelable(Cate.class.getClassLoader());
        this.style = in.readParcelable(Style.class.getClassLoader());
        this.vodFlags = in.createTypedArrayList(Flag.CREATOR);
        this.site = in.readParcelable(Site.class.getClassLoader());
    }

    public static final Creator<Vod> CREATOR = new Creator<>() {
        @Override
        public Vod createFromParcel(Parcel source) {
            return new Vod(source);
        }

        @Override
        public Vod[] newArray(int size) {
            return new Vod[size];
        }
    };

    @Override
    public boolean isSameItem(Vod other) {
        return equals(other);
    }

    @Override
    public boolean isSameContent(Vod other) {
        return getVodName().equals(other.getVodName()) && getVodPic().equals(other.getVodPic()) && getVodRemarks().equals(other.getVodRemarks()) && Objects.equals(getSite(), other.getSite());
    }
}
