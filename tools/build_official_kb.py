import json
import re
import ssl
import subprocess
import sys
import urllib.request
from pathlib import Path
from datetime import datetime

from bs4 import BeautifulSoup

ROOT = Path(__file__).resolve().parents[1]
RAW_DIR = ROOT / "data" / "kb-official" / "raw"
TEXT_DIR = ROOT / "data" / "kb-official" / "text"
RES_DIR = ROOT / "server" / "src" / "main" / "resources" / "kb"
DEPLOY_DIR = ROOT / "deploy"

DOCS = [
    {
        "id": 1, "code": "P01", "crop": "综合", "disease": "主要病虫害发生趋势",
        "title": "2026年全省农作物主要病虫害发生趋势预报",
        "source": "山西省农业农村厅 / 山西省植物保护植物检疫中心", "level": "A",
        "url": "https://nynct.shanxi.gov.cn/sndt/nyyw/202601/t20260109_10036254.html",
        "threshold": "全省农作物病虫害预计发生7990万亩次；小麦重点关注两虫五病，玉米重点关注六虫四病，马铃薯晚疫病北部主产区局部偏重。"
    },
    {
        "id": 2, "code": "P02", "crop": "综合", "disease": "粮食作物重大病虫害",
        "title": "2025年粮食作物重大病虫害防控技术方案",
        "source": "农业农村部 / 全国农技推广服务中心", "level": "A",
        "url": "https://www.moa.gov.cn/xw/zxfb/202502/t20250228_6470753.htm",
        "threshold": "条锈病病叶率0.5%—1%；纹枯病病株率10%；白粉病病叶率10%；叶锈病病叶率5%；麦蜘蛛33厘米行长螨量200头或每株6头；蚜虫百株200头、百穗800头；吸浆虫每10复网20头；飞蝗0.5头/㎡，土蝗10头/㎡。"
    },
    {
        "id": 3, "code": "P03", "crop": "园艺", "disease": "园艺作物重大病虫害",
        "title": "2025年园艺作物重大病虫害防控技术方案",
        "source": "农业农村部 / 全国农技推广服务中心", "level": "A",
        "url": "https://www.moa.gov.cn/xw/zxfb/202502/t20250228_6470757.htm",
        "threshold": "设施黄瓜温度22—28℃、相对湿度80%以上重点防霜霉病和靶斑病；防虫网60—80目；释放天敌后2天内避免化学杀虫杀螨剂；采收期先采收后施药。"
    },
    {
        "id": 4, "code": "P04", "crop": "综合", "disease": "重大病虫害防控",
        "title": "2026年吕梁市农作物重大病虫害防控技术方案",
        "source": "吕梁市农业农村局", "level": "B",
        "url": "https://www.lvliang.gov.cn/llxxgk/zfxxgk/xxgkml/gbmwj/snw/fdzdgknr_55123/zcwjjjd_55127/202607/t20260703_2044309.html",
        "threshold": "按小麦、玉米、马铃薯、谷子高粱、大豆、果树、蔬菜等专项方案开展达标防治；保护剂与治疗剂交替使用，严格遵守安全间隔期。"
    },
    {
        "id": 5, "code": "P05", "crop": "综合", "disease": "重大病虫及草鼠防控",
        "title": "2025年吕梁市农作物重大病虫及草鼠防控技术方案",
        "source": "吕梁市农业农村局", "level": "B",
        "url": "https://www.lvliang.gov.cn/llxxgk/zfxxgk/xxgkml/gbmwj/snw/fdzdgknr_55123/zcwjjjd_55127/202504/t20250416_1945281.html",
        "threshold": "条锈病0.5%—1%；纹枯病10%；白粉病10%；麦蜘蛛200头/33厘米；蚜虫百株200头、百穗800头；飞蝗0.5头/㎡，土蝗10头/㎡；鼠害农田3%、农舍1%。"
    },
    {
        "id": 6, "code": "P06", "crop": "综合", "disease": "重大病虫及草鼠防控",
        "title": "2025年汾阳市农作物重大病虫及草鼠防控技术方案",
        "source": "汾阳市农业农村局", "level": "B",
        "url": "http://fenyang.gov.cn/zwgk/chnl1045/zfbm/chnl1502/chnl2957/202506/t20250606_1956535.shtml",
        "threshold": "马铃薯晚疫病中等局部偏重；谷子、高粱、大豆、设施蔬菜、苹果、葡萄等分作物提出绿色防控和精准施药措施。"
    },
    {
        "id": 7, "code": "P07", "crop": "小麦", "disease": "小麦春季重大病虫害",
        "title": "2026年山西省小麦春季重大病虫害防控技术方案",
        "source": "长治市农业农村局", "level": "B",
        "url": "https://nyncj.changzhi.gov.cn/fwsn/njtg/202603/t20260316_3147388.html",
        "threshold": "麦蜘蛛平均每33厘米行长螨量200头或每株6头以上；百株蚜量200头；白粉病病叶率10%；赤霉病抽穗扬花期遇阴雨见花打药或看天施药。"
    },
    {
        "id": 8, "code": "P10", "crop": "小麦", "disease": "小麦安全越冬",
        "title": "2026年小麦安全越冬技术指导意见",
        "source": "山西省人民政府 / 山西省农业农村厅", "level": "A",
        "url": "https://www.shanxi.gov.cn/ywdt/sxyw/202611/t20261119_10262612.shtml",
        "threshold": "控旺稳群、防冻保苗、促弱转壮、压减病虫；病虫草害越冬基数偏高时需强化冬前病虫草害防控。"
    },
    {
        "id": 9, "code": "P11", "crop": "玉米", "disease": "玉米重大病虫害",
        "title": "2024年玉米重大病虫害防控技术方案",
        "source": "农业农村部", "level": "A",
        "url": "https://www.moa.gov.cn/gk/nszd_1/nszd_2/202403/t20240308_6450963.htm",
        "threshold": "叶斑类病害发病初期施药，视病情隔7—10天再喷；草地贪夜蛾、玉米螟等抓住低龄幼虫窗口期；穗腐病抓大喇叭口至抽雄期、吐丝至乳熟期。"
    },
    {
        "id": 10, "code": "P12", "crop": "玉米", "disease": "玉米重大病虫害",
        "title": "2025年玉米重大病虫害防控技术方案",
        "source": "中国农村网 / 全国农技中心", "level": "C",
        "url": "http://journal.crnews.net/nmwz/2025n/d4q/kjxx/971433_20250427093214.html",
        "threshold": "叶部病害发病初期施药，视病情隔7—10天再喷；草地贪夜蛾、玉米螟等低龄幼虫期防治；穗腐病抓大喇叭口至抽雄期、吐丝至乳熟期。"
    },
    {
        "id": 11, "code": "P13", "crop": "玉米", "disease": "玉米春播病虫防控",
        "title": "2025年玉米春播生产技术意见",
        "source": "农业农村部", "level": "A",
        "url": "https://www.moa.gov.cn//xw/zxfb/202503/t20250325_6472310.htm",
        "threshold": "播期重点防控地下害虫、蓟马、甜菜夜蛾等；草地贪夜蛾、棉铃虫、玉米螟等穗期害虫偏重发生风险高，需加强关键期防控。"
    },
    {
        "id": 12, "code": "P14", "crop": "玉米", "disease": "玉米中后期病虫害",
        "title": "抓好玉米中后期病虫害防控",
        "source": "太原广电网 / 山西省植保植检中心", "level": "C",
        "url": "https://tytv5-web.sxtygdy.com/cms/rmt2018_html/60/60tytx/60tytxml/ny/snyw/snywzx/2094252.shtml",
        "threshold": "玉米大斑病、茎腐病、穗腐病、褐斑病、纹枯病在降雨偏多区域有流行隐患；红蜘蛛、双斑萤叶甲在中北部少雨区域偏重发生；重点抓喇叭口至灌浆期统防统治。"
    },
]

NOISE = ["登录", "注册", "网站地图", "联系我们", "版权所有", "扫一扫", "首页", "上一页", "下一页", "打印本页", "关闭窗口"]


def fetch(url: str) -> str:
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 graduation-project-kb/1.0"})
    context = ssl._create_unverified_context()
    with urllib.request.urlopen(req, timeout=30, context=context) as resp:
        data = resp.read()
    for enc in ("utf-8", "gb18030", "gbk"):
        try:
            return data.decode(enc)
        except UnicodeDecodeError:
            continue
    return data.decode("utf-8", errors="ignore")


def extract_text(html: str) -> str:
    soup = BeautifulSoup(html, "lxml")
    for tag in soup(["script", "style", "noscript", "nav", "header", "footer", "form"]):
        tag.decompose()
    selectors = [".TRS_Editor", ".v_news_content", ".article-content", ".article", ".content", "#zoom", "main", "body"]
    node = None
    for selector in selectors:
        candidate = soup.select_one(selector)
        if candidate and len(candidate.get_text(" ", strip=True)) > 300:
            node = candidate
            break
    if node is None:
        node = soup.body or soup
    lines = []
    for line in node.get_text("\n", strip=True).splitlines():
        line = re.sub(r"\s+", " ", line).strip()
        if len(line) < 2:
            continue
        if any(word in line for word in NOISE):
            continue
        lines.append(line)
    text = "\n".join(lines)
    return re.sub(r"\n{3,}", "\n\n", text)


def sql_escape(value: str) -> str:
    return value.replace("\\", "\\\\").replace("'", "''").replace("\n", "\\n")


def main():
    for directory in (RAW_DIR, TEXT_DIR, RES_DIR, DEPLOY_DIR):
        directory.mkdir(parents=True, exist_ok=True)

    result = []
    failures = []
    for doc in DOCS:
        code = doc["code"]
        try:
            html = fetch(doc["url"])
            (RAW_DIR / f"{code}.html").write_text(html, encoding="utf-8")
            text = extract_text(html)
            if len(text) < 200:
                raise RuntimeError("正文抽取过短，疑似页面结构无法识别")
            (TEXT_DIR / f"{code}.txt").write_text(text, encoding="utf-8")
            item = {
                "id": doc["id"],
                "docNo": f"资料{doc['id']}",
                "title": doc["title"],
                "crop": doc["crop"],
                "disease": doc["disease"],
                "sourceName": doc["source"],
                "sourceUrl": doc["url"],
                "sourceLevel": doc["level"],
                "keyThreshold": doc["threshold"],
                "status": 1,
                "content": text
            }
            result.append(item)
            print(f"OK {code} chars={len(text)} title={doc['title']}")
        except Exception as exc:
            failures.append({"code": code, "url": doc["url"], "error": str(exc)})
            print(f"FAIL {code} {exc}")

    json_path = RES_DIR / "official-kb.json"
    json_path.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding="utf-8")

    sql_lines = [
        "-- 官方权威知识资料入库脚本（由 tools/build_official_kb.py 生成）",
        "USE agri_prescription;",
        "SET @col = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='agri_prescription' AND TABLE_NAME='kb_document' AND COLUMN_NAME='source_level');",
        "SET @sql = IF(@col = 0, 'ALTER TABLE kb_document ADD COLUMN source_level VARCHAR(16)', 'SELECT 1');",
        "PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;",
        "SET @col = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='agri_prescription' AND TABLE_NAME='kb_document' AND COLUMN_NAME='key_threshold');",
        "SET @sql = IF(@col = 0, 'ALTER TABLE kb_document ADD COLUMN key_threshold TEXT', 'SELECT 1');",
        "PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;",
        "",
    ]
    for item in result:
        sql_lines.append(
            "INSERT IGNORE INTO kb_document "
            "(id, doc_no, title, crop, disease, source_name, source_url, source_level, key_threshold, content, status) VALUES "
            f"({item['id']}, '{sql_escape(item['docNo'])}', '{sql_escape(item['title'])}', "
            f"'{sql_escape(item['crop'])}', '{sql_escape(item['disease'])}', '{sql_escape(item['sourceName'])}', "
            f"'{sql_escape(item['sourceUrl'])}', '{sql_escape(item['sourceLevel'])}', "
            f"'{sql_escape(item['keyThreshold'])}', '{sql_escape(item['content'])}', 1);"
        )
    (DEPLOY_DIR / "kb-official.sql").write_text("\n".join(sql_lines), encoding="utf-8")

    report = {
        "generatedAt": datetime.now().isoformat(timespec="seconds"),
        "success": len(result),
        "failed": failures,
        "jsonPath": str(json_path),
        "sqlPath": str(DEPLOY_DIR / "kb-official.sql"),
    }
    (ROOT / "data" / "kb-official" / "download-report.json").write_text(
        json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    print("DONE", json.dumps(report, ensure_ascii=False))

    append_script = ROOT / "tools" / "append_official_kb_extra.py"
    if append_script.exists():
        print("APPEND_EXTRA", append_script)
        subprocess.run([sys.executable, str(append_script)], check=True)


if __name__ == "__main__":
    main()
