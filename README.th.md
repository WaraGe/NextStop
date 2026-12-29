<div align="center">

# NextStop

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | **ไทย**

เมื่อใกล้ถึงจุดลงรถในปูซานหรือยางซาน NextStop จะหยุดวิดีโอชั่วคราว พร้อมสั่นและแสดงการแจ้งเตือน

[APK ล่าสุด](https://github.com/WaraGe/NextStop/releases/latest) · [บันทึกการเปลี่ยนแปลง](CHANGELOG.md) · [บันทึกรุ่น v0.1.21](docs/releases/v0.1.21.md) · [บันทึกรุ่น v0.1.20](docs/releases/v0.1.20.md)

**v0.1.21** เพิ่มปุ่มการแจ้งเตือนระหว่างนั่งให้ทุกประเภท (แจ้งเตือนล่วงหน้า สถานีเปลี่ยนเส้นทาง และลงรถ: [+5 นาที] · [ถึงแล้ว] · [หยุดชั่วคราว/ทำต่อ] และ [ยืนยัน] · [นั่งอีกครั้ง] บนการแจ้งเตือนลง) เพิ่มการสั่นซ้ำหนึ่งครั้งเมื่อยังไม่ยืนยัน (ปิดไว้เป็นค่าเริ่มต้น · 10/20/30 วินาที) และตัวเลือกเสียงแนะนำเรื่องความเร็ว (0.8×/1.0×/1.3×) อ่านสั้น และเปิด/ปิดตามประเภทการแจ้งเตือน ช่องตัวเลขทุกช่องใช้ตัวเลื่อนแบบเดียวกัน: แตะเลือกด้วยวงล้อ กด −/+ ทีละ 1 หรือพิมพ์ด้วยแป้นตัวเลข และค่าที่เกินช่วงจะถูกปฏิเสธทันทีด้วย `잘못된 값입니다 (허용 범위: …)` (`Views.numberBox` · `NumericInput` · `AlertFollowUp`).

**v0.1.20** เพิ่มปุ่ม**การดำเนินการบนการแจ้งเตือน** ([+5 นาที] · [ถึงแล้ว] · [หยุดชั่วคราว/ทำต่อ]) บนการแจ้งเตือนระหว่างนั่ง และเพิ่มปุ่ม**[ฟังตัวอย่าง]**เสียงแนะนำกับโหมด**พูดเฉพาะเมื่อต่อหูฟัง/บลูทูธ**ในการตั้งค่า (`VoiceRoute` · `VoiceAnnouncer`) โดยไม่เพิ่มสิทธิ์ และคงแถบแท็บคริสตัลกับหน้าแรกแบบฮีโร่ของ v0.1.19 ไว้เหมือนเดิม

## เริ่มต้นใช้งาน

เลือกสายรถไฟและสถานีต้นทางกับปลายทาง หรือบันทึกเส้นทางรถเมล์ ตรวจสอบเวลาเดินทางและเวลาแจ้งเตือนล่วงหน้าแล้วเริ่มนับถอยหลัง เพิ่มเส้นทางที่ใช้บ่อยเป็นรายการโปรดได้ แท็บเล็ตที่ไม่มี GPS ใช้ระบบอัตโนมัติตามตำแหน่งในคำสั่งลัดของ iPhone เพื่อเรียกเว็บฮุกในเครือข่ายได้

แชร์เวลาถึงโดยประมาณและเปรียบเทียบเวลาเดินทางที่ผ่านมาได้ เวลาประมาณไม่รวมการรอและการเปลี่ยนสาย โปรดตรวจสอบค่าโดยสารและตารางเวลากับผู้

จำนวนสถานีที่เหลือเป็นการประมาณตามสัดส่วนเวลาจึงแสดงเป็น **`시간 기준 약 N정거장`** (`StopEstimate`) เส้นทางรถเมล์ที่ไม่ทราบจำนวนสถานีจะแจ้งก่อนออกเดินทางว่าการแจ้งเตือนล่วงหน้าเปลี่ยนเป็นนาทีและแก้ไขได้ เมื่อปรับเวลาจากความล่าช้าจะแสดง**การเปลี่ยนแปลงเวลาถึง** (`DelayNotice`) ที่ด้านบนสุดของการ์ดก่อนให้บริการ

เปิด **เสียงแนะนำ** ในการตั้งค่า › การทำงานแจ้งเตือนลง แล้วระบบจะอ่านเสียงแจ้งเตือนล่วงหน้า สถานีเปลี่ยนเส้นทาง และแจ้งเตือนลงด้วย TTS ของอุปกรณ์ (`VoiceGuide`) โดยไม่ต้องขอสิทธิ์เพิ่ม ช่วยให้ไม่พลาดจุดลงรถแม้กำลังดูวิดีโอหรือฟังเพลงด้วยหูฟัง

**v0.1.19** หน้าแรกแสดงจำนวนสถานีที่เหลือ (หรือนาทีที่เหลือ) เป็น**ฮีโร่**ตัวเลขขนาด 40sp พร้อมเส้นความคืบหน้าบาง ๆ และปุ่มหลักปุ่มเดียว ส่วนรายละเอียดอื่น ๆ ถูกเก็บไว้ในแถบพับ "รายละเอียด" (`UiSpec`: ระยะห่าง 8 · 16 · 24dp และสูตรมุมโค้งศูนย์กลางรวม 9 ข้อ) แถบแท็บลอยล่าง (`LiquidGlassTabBar`) เป็นแคปซูล**คริสตัล**แก้วโปร่งแสงคมชัดที่**ไม่มีฟรอสต์เบลอ 0%** ทั้งแคปซูลด้านนอกและแคปซูลที่เลือกเป็นแก้วโปร่งแสง เส้นขอบสเปกกูลาร์และไฮไลต์เลนส์ด้านบนอยู่เฉพาะบนชิ้นแก้วของแถบแท็บเท่านั้น (ลากเพื่อเลือก ขยาย 1.07× ดีดกลับแบบสปริง สั่นเบา)

## สิทธิ์ (น้อยที่สุด)

`INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`,
`POST_NOTIFICATIONS`, `VIBRATE`, เสริม `ACCESS_FINE_LOCATION` (ขอเฉพาะเมื่อเปิด GPS),
`REQUEST_INSTALL_PACKAGES` (เฉพาะหน้าจอติดตั้งของอัปเดตในแอป)

ไม่มี `ACCESS_BACKGROUND_LOCATION`, `SYSTEM_ALERT_WINDOW`, สิทธิ์พื้นที่เก็บข้อมูล, root, Xposed/Zygisk
ไฟล์สำรองใช้ SAF (หน้าจอเลือกไฟล์ของระบบ) โดยไม่ต้องมีสิทธิ์เพิ่ม

<details>
<summary>การสร้างและทดสอบ</summary>

ต้องใช้: JDK 17, Android SDK platform 35 + build-tools 35.0.0 (`aapt2`, `d8`, `zipalign`, `apksigner`) ไม่ใช้ Gradle

<div align="left">

```bash
./build.sh                 # → nextstop-unsigned.apk (ใช้ ANDROID_HOME หรือ /workspace/.cache/toolchain/sdk)
sh tests/run-tests.sh      # ทดสอบหน่วย JVM บนเดสก์ท็อป (4404 การตรวจสอบ)
```

</div>

ลงนาม (APK Signature Scheme v3 เท่านั้น, minSdk 28):

<div align="left">

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.10.apk nextstop-unsigned.apk
```

</div>

keystore สำหรับรุ่นอยู่ นอก repository ที่ `/workspace/nextstop-keystore/` (ห้าม commit `*.jks` หรือ `keystore.env`)
SHA-256 ของใบรับรอง: `1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`

</details>

## สัญญาอนุญาต

GPL-3.0-only ดู `LICENSE` และ `THIRD_PARTY_NOTICES.md`

[README ฉบับก่อนหน้า](https://github.com/WaraGe/NextStop/blob/dc32e150036d0bc69c79eb25cd357769753162e9/README.th.md)

<details>
<summary>ลิงก์เพิ่มเติม</summary>

[v0.1.21](docs/releases/v0.1.21.md) · [v0.1.20](docs/releases/v0.1.20.md) · [v0.1.19](docs/releases/v0.1.19.md) · [v0.1.18](docs/releases/v0.1.18.md) · [v0.1.17](docs/releases/v0.1.17.md) · [v0.1.16](docs/releases/v0.1.16.md) · [v0.1.15](docs/releases/v0.1.15.md) · [v0.1.14](docs/releases/v0.1.14.md) · [v0.1.13](docs/releases/v0.1.13.md) · [v0.1.12](docs/releases/v0.1.12.md) · [v0.1.11](docs/releases/v0.1.11.md) · [v0.1.10](docs/releases/v0.1.10.md) · [v0.1.9](docs/releases/v0.1.9.md) · [v0.1.8](docs/releases/v0.1.8.md) · [v0.1.7](docs/releases/v0.1.7.md) · [v0.1.6](docs/releases/v0.1.6.md) · [v0.1.5](docs/releases/v0.1.5.md) · [v0.1.4](docs/releases/v0.1.4.md) · [v0.1.3](docs/releases/v0.1.3.md) · [v0.1.2](docs/releases/v0.1.2.md) · [v0.1.1](docs/releases/v0.1.1.md) · [v0.1.0](docs/releases/v0.1.0.md) · [v0.0.9](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [การเปรียบเทียบแอป](docs/BENCHMARK.md) · [docs/SOURCES.md](docs/SOURCES.md)

</details>

</div>
