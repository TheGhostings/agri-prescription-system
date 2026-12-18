import json
from pathlib import Path
from datetime import datetime

ROOT = Path(__file__).resolve().parents[1]
RES_DIR = ROOT / "server" / "src" / "main" / "resources" / "kb"
DEPLOY_DIR = ROOT / "deploy"
RAW_DIR = ROOT / "data" / "kb-official"

EXTRA_DOCS = [
    {
        "id": 13, "code": "E01", "crop": "高粱", "disease": "高粱主要病虫害",
        "title": "高粱主要病虫害综合防控技术规程",
        "source": "山西省市场监督管理局 / 山西省农业农村厅 / 山西省植物保护植物检疫中心",
        "level": "A",
        "url": "https://scjgj.shanxi.gov.cn/gzzt/bzgl/dfbzcx/202312/P020231212300975358600.pdf",
        "threshold": "高粱不宜重茬，宜2—3年轮作；杀虫灯每30000—40000平方米一盏，灯间距100米，接虫口距地面1.8—2.0米，20:00至次日6:00开灯；黄板20厘米×30厘米，每667平方米20—30块；性诱剂每667平方米3—5个；天敌与蚜虫比小于1:120时释放瓢虫，亩释放500—1000头；60克/升戊唑醇悬浮种衣剂100—150毫升/100千克种子防治丝黑穗病；防控档案保存2年以上。",
        "text": "gaoliang_clean.txt",
    },
    {
        "id": 14, "code": "E02", "crop": "谷子", "disease": "谷子主要病虫害",
        "title": "谷子主要病虫害综合防控技术规程",
        "source": "山西省市场监督管理局 / 山西省农业农村厅 / 山西省植物保护植物检疫中心",
        "level": "A",
        "url": "https://scjgj.shanxi.gov.cn/gzzt/bzgl/dfbzcx/202411/P020241126359512098784.pdf",
        "threshold": "与薯类、豆类、玉米、高粱等作物实行2—3年轮作；播前7天晒种2—3天，55℃温水浸种15分钟；地温连续5天稳定通过10℃以上为适播期，播种深度2—4厘米；性诱剂每667平方米4—6个，诱捕器间隔15—20米；糖醋液每667平方米10—20盆，糖:醋:酒:水=1.5:1:1:10；杀虫灯20:00开灯、次日5:00关灯；纹枯病病株达5%时施药；档案保存2年以上。",
        "text": "guzi_clean.txt",
    },
    {
        "id": 15, "code": "D01", "crop": "马铃薯", "disease": "马铃薯中后期病虫害",
        "title": "2022年山西省马铃薯生产中后期病虫害防控技术指导意见",
        "source": "晋中国家农高区 / 山西农业农村发布",
        "level": "B",
        "url": "https://ng.sxjz.gov.cn/zhng/zjdh/content_424917",
        "threshold": "重点防控五病三虫：晚疫病、早疫病、黑痣病、黑胫病、茎腐病、二十八星瓢虫、蚜虫、豆芫菁。晚疫病在空气相对湿度大于90%、温度3—29℃时易发生，最适16—21℃；日均气温10—25℃、相对湿度80%以上持续3天以上可预防喷施；出现中心病株立即喷药并清除病株；北部一作区生长季用药3—4次，一般间隔5—7天；早疫病隔7—10天喷一次，连喷2—3次；施药后4—6小时内遇雨应及时补施。",
        "text": "potato_clean.txt",
    },
    {
        "id": 16, "code": "F02", "crop": "苹果", "disease": "苹果病虫害绿色防控",
        "title": "临猗县苹果病虫害绿色防控主推技术",
        "source": "临猗县人民政府公开页面 / 稷山县人民政府网站镜像 / 山西省农业农村厅公开答复",
        "level": "B",
        "url": "https://www.sxly.gov.cn/doc/2024/04/11/437665.shtml",
        "threshold": "技术模式为农业措施+物理诱杀+生物防治+科学用药。重点对象包括苹果黄蚜、绿盲蝽、苹小卷叶蛾、金纹细蛾、毒蛾、红蜘蛛、白粉病、斑点落叶病、褐斑病、腐烂病、干腐病、轮纹病等。核心措施包括清洁果园、树干涂白、合理水肥管理、杀虫灯、性诱剂、黄板、诱虫带、以螨治螨、多抗霉素及科学轮换用药。正式用药以最新农药登记标签为准。",
        "text": "apple_clean.txt",
    },
    {
        "id": 17, "code": "G02", "crop": "蔬菜", "disease": "夏季蔬菜生产与病虫害防控",
        "title": "2025年夏季蔬菜生产技术指导意见",
        "source": "农业农村部种植业管理司 / 全国农业技术推广服务中心",
        "level": "A",
        "url": "https://www.moa.gov.cn/gk/nszd_1/2025n/202506/t20250623_6474873.htm",
        "threshold": "育苗设施气温持续高于32℃启用外遮阳并开启顶通风和侧通风；持续高于35℃开启湿帘—风机或环流风机强制通风降温。每亩悬挂20—25张黄蓝板监测诱杀粉虱、蓟马、蚜虫；每7—10天喷施枯草芽孢杆菌、多抗霉素或保护性杀菌剂预防猝倒病、立枯病、炭疽病。果菜类晴天10:00—16:00覆盖遮光率60%左右遮阳网；高温时段11:00—15:00短时微喷或弥雾降温。叶菜可用40目防虫网全生育期浮动覆盖。坐果后0.3%—0.5%磷酸二氢钾和0.3%尿素混合液喷施3—5次，间隔7—10天。",
        "text": "vegetable_clean.txt",
    },
]


def sql_escape(value: str) -> str:
    return value.replace("\\", "\\\\").replace("'", "''").replace("\n", "\\n")


def main():
    json_path = RES_DIR / "official-kb.json"
    data = json.loads(json_path.read_text(encoding="utf-8"))
    existing_ids = {item["id"] for item in data}

    for doc in EXTRA_DOCS:
        if doc["id"] in existing_ids:
            continue
        text = (RAW_DIR / doc["text"]).read_text(encoding="utf-8").strip()
        if len(text) < 200:
            raise RuntimeError(f"{doc['text']} 正文过短")
        data.append({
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
            "content": text,
        })
        print(f"ADDED id={doc['id']} title={doc['title']} chars={len(text)}")

    data.sort(key=lambda item: item["id"])
    json_path.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")

    sql_lines = [
        "-- 官方权威知识资料入库脚本（由 tools/build_official_kb.py 与 tools/append_official_kb_extra.py 生成）",
        "USE agri_prescription;",
        "SET @col = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='agri_prescription' AND TABLE_NAME='kb_document' AND COLUMN_NAME='source_level');",
        "SET @sql = IF(@col = 0, 'ALTER TABLE kb_document ADD COLUMN source_level VARCHAR(16)', 'SELECT 1');",
        "PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;",
        "SET @col = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='agri_prescription' AND TABLE_NAME='kb_document' AND COLUMN_NAME='key_threshold');",
        "SET @sql = IF(@col = 0, 'ALTER TABLE kb_document ADD COLUMN key_threshold TEXT', 'SELECT 1');",
        "PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;",
        "",
    ]
    for item in data:
        sql_lines.append(
            "INSERT IGNORE INTO kb_document "
            "(id, doc_no, title, crop, disease, source_name, source_url, source_level, key_threshold, content, status) VALUES "
            f"({item['id']}, '{sql_escape(item['docNo'])}', '{sql_escape(item['title'])}', "
            f"'{sql_escape(item['crop'])}', '{sql_escape(item['disease'])}', '{sql_escape(item['sourceName'])}', "
            f"'{sql_escape(item['sourceUrl'])}', '{sql_escape(item['sourceLevel'])}', "
            f"'{sql_escape(item['keyThreshold'])}', '{sql_escape(item['content'])}', 1);"
        )
    sql_path = DEPLOY_DIR / "kb-official.sql"
    sql_path.write_text("\n".join(sql_lines), encoding="utf-8")
    print("DONE total=", len(data), "generatedAt=", datetime.now().isoformat(timespec="seconds"))


if __name__ == "__main__":
    main()
