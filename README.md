# Vix — S&P 500 Correlation (Android)

แอปอนาลิเออส์: ดึงราคาหุ้นรายวัน คำนวณ Pearson correlation และ beta ของ daily log-returns
เทียบกับดัชนี S&P 500 (`^SPX`) แล้ววาด **scatter plot** ทั้งภาพรวมและรายตัว

## ดาวน์โหลดติดตั้ง

ไฟล์ APK ล่าสุดอยู่ที่ GitHub Release:

- หน้า Release: https://github.com/ttheman239-bot/vix/releases/tag/latest
- ลิงก์ตรง: https://github.com/ttheman239-bot/vix/releases/download/latest/Vix-StockCorrelation-debug.apk

วิธีติดตั้ง:
1. แตะลิงก์ APK บนมือถือ Android
2. อนุญาต "Install unknown apps" สำหรับเบราว์เซอร์/ไฟล์เมเนเจอร์
3. แตะไฟล์ที่ดาวน์โหลดเพื่อติดตั้ง

> APK เป็นแบบ debug-signed สำหรับติดตั้งทดลอง ไม่ใช่ production

## ฟีเจอร์

- ดึงข้อมูลฟรีจาก Stooq (ไม่ต้องลงทะเบียน/ไม่ต้อง API key)
- คำนวณคู่กับ `^SPX` ขนานพร้อมกันทุกหุ้น
- เลือกช่วงข้อมูล 30 / 90 / 180 วัน
- มุมมองรวม: scatter (β, correlation) ของหุ้นทุกตัว
- แตะแถวรายชื่อ → scatter รายตัวระหว่าง daily log-returns ของหุ้นนั้นกับ ^SPX
- รายชื่อเรียงตามค่าสัมบูรณ์ของ correlation มาก→น้อย

## โครงสร้างโค้ด

```
app/src/main/java/com/vix/stockcorr/
├── MainActivity.kt              # UI หลัก ผูกชาร์ตและ list
├── data/
│   ├── StooqClient.kt           # OkHttp + parse CSV จาก stooq.com
│   └── Symbols.kt               # รายชื่อหุ้น top S&P 500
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
