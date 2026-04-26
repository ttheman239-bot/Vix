# Vix — S&P 500 Correlation (Android)

แอปอนาลิเออส์: ดึงราคาหุ้นรายวัน คำนวณ Pearson correlation และ beta ของ daily log-returns
เทียบกับดัชนี S&P 500 (`^GSPC`) แล้ววาด **scatter plot** ทั้งภาพรวมและรายตัว

## ดาวน์โหลดติดตั้ง

แต่ละ build ออก 2 ลิงก์:

### ลิงก์เวอร์ชันถาวร (แนะนำสำหรับอ้างอิง)
รูปแบบ: `https://github.com/ttheman239-bot/Vix/releases/download/v<X.Y.Z>/Vix-StockCorrelation-v<X.Y.Z>-debug.apk`

| เวอร์ชัน | สิ่งที่เปลี่ยน | ลิงก์ |
| --- | --- | --- |
| v0.2.0 | สลับ data source เป็น Yahoo Finance v8 (แก้ปัญหา Stooq ดึงไม่ขึ้น) | [Vix-v0.2.0.apk](https://github.com/ttheman239-bot/Vix/releases/download/v0.2.0/Vix-StockCorrelation-v0.2.0-debug.apk) |
| v0.1.0 | เวอร์ชันแรก ใช้ Stooq CSV (เลิกใช้แล้ว) | — |

### ลิงก์ "latest" (rolling — ชี้ APK ใหม่สุดเสมอ)
- หน้า Release: https://github.com/ttheman239-bot/Vix/releases/tag/latest
- ดาวน์โหลดตรง: ดูใต้หน้า release นั้น (ชื่อไฟล์มีเลขเวอร์ชันกำกับเสมอ)

วิธีติดตั้ง:
1. เปิดลิงก์บนมือถือ Android
2. อนุญาต "Install unknown apps" สำหรับเบราว์เซอร์/ไฟล์เมเนเจอร์
3. แตะไฟล์ที่ดาวน์โหลดเพื่อติดตั้ง

> APK เป็นแบบ debug-signed สำหรับติดตั้งทดลอง ไม่ใช่ production

## ฟีเจอร์

- ดึงข้อมูลฟรีจาก Yahoo Finance (ไม่ต้องลงทะเบียน/ไม่ต้อง API key)
- คำนวณคู่กับ `^GSPC` ขนานพร้อมกันทุกหุ้น (coroutines)
- เลือกช่วงข้อมูล 30 / 90 / 180 วัน (range อัตโนมัติ 3mo / 6mo / 1y)
- มุมมองรวม: scatter (β, correlation) ของหุ้นทุกตัว
- แตะแถวรายชื่อ → scatter รายตัวระหว่าง daily log-returns ของหุ้นนั้นกับ ^GSPC
- รายชื่อเรียงตามค่าสัมบูรณ์ของ correlation มาก→น้อย
- หากหุ้นบางตัวดึงไม่ได้ จะแสดงรายชื่อในแถบสถานะแทนที่จะ crash

## วิธีออกเวอร์ชันใหม่

แก้โค้ด → bump `VERSION_NAME` (และ `VERSION_CODE`) ใน `gradle.properties` → push
GitHub Actions จะ build APK และเผยแพร่ทั้ง release `vX.Y.Z` (ถาวร) และอัปเดต `latest` ให้อัตโนมัติ

## โครงสร้างโค้ด

```
app/src/main/java/com/vix/stockcorr/
├── MainActivity.kt              # UI หลัก ผูกชาร์ตและ list
├── data/
│   ├── MarketDataClient.kt      # OkHttp + parse Yahoo Finance v8 chart JSON
│   └── Symbols.kt               # รายชื่อหุ้น top S&P 500 + Yahoo ticker mapping
├── ui/
│   ├── CorrelationViewModel.kt  # โหลด/คำนวณคู่ขนานด้วย coroutines
│   └── CorrelationAdapter.kt    # RecyclerView รายการหุ้น
└── util/
    └── Correlation.kt           # logReturns / pearson / beta / alignedReturns
```

## Build เอง (ต้องมี Android SDK)

```bash
./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```
