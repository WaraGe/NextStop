# NextStop

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | **ไทย**

**แจ้งเตือนลงรถและหยุดวิดีโอชั่วคราวสำหรับปูซาน · ยังซาน** — แอป Android เขียนด้วย pure Java (minSdk 28 / targetSdk 35)
[APK ล่าสุด](https://github.com/WaraGe/NextStop/releases/latest) · [บันทึกการเปลี่ยนแปลง](CHANGELOG.md) · [บันทึกรุ่น v0.1.13](docs/releases/v0.1.13.md) · [บันทึกรุ่น v0.1.12](docs/releases/v0.1.12.md) · [บันทึกรุ่น v0.1.11](docs/releases/v0.1.11.md) · [บันทึกรุ่น v0.1.10](docs/releases/v0.1.10.md) · [บันทึกรุ่น v0.1.9](docs/releases/v0.1.9.md) · [บันทึกรุ่น v0.1.8](docs/releases/v0.1.8.md) · [บันทึกรุ่น v0.1.7](docs/releases/v0.1.7.md) · [บันทึกรุ่น v0.1.6](docs/releases/v0.1.6.md) · [บันทึกรุ่น v0.1.5](docs/releases/v0.1.5.md) · [บันทึกรุ่น v0.1.4](docs/releases/v0.1.4.md) · [บันทึกรุ่น v0.1.3](docs/releases/v0.1.3.md) · [บันทึกรุ่น v0.1.2](docs/releases/v0.1.2.md) · [บันทึกรุ่น v0.1.1](docs/releases/v0.1.1.md) · [บันทึกรุ่น v0.1.0](docs/releases/v0.1.0.md) · [บันทึกรุ่น v0.0.9](docs/releases/v0.0.9.md) · [v0.0.8](docs/releases/v0.0.8.md) · [v0.0.7](docs/releases/v0.0.7.md) · [v0.0.6](docs/releases/v0.0.6.md) · [การเปรียบเทียบแอป](docs/BENCHMARK.md)

NextStop ช่วยให้คุณไม่ลงผิดป้าย เลือกสถานีรถไฟฟ้าหรือป้ายรถเมล์ในปูซาน/ยังซาน แล้วเริ่มนับถอยหลัง เมื่อถึงจุดหมาย
NextStop จะ**หยุดวิดีโอที่กำลังเล่นอยู่ชั่วคราว สั่น และแสดงป๊อปอัปแจ้งเตือน** บนแท็บเล็ตที่ไม่มี GPS
(OPPO Pad Mini OPD2515) สามารถใช้ **ออโตเมชันตำแหน่งของ iPhone Shortcuts** เรียกเว็บฮุกในเครื่องของ NextStop ได้

เวอร์ชันปัจจุบัน: **v0.1.13** (`versionCode 23`)

> **v0.1.13 — ความปลอดภัยของตัวแยกวิเคราะห์ · ปิดบังคีย์ส่วนตัว · เก็บงาน UI: `AppUpdater` ปฏิเสธอักขระควบคุมดิบใน JSON · `DiagnosticLog` ปิดบังบล็อกกุญแจส่วนตัว PEM (`PRIVATE_KEY_BLOCK`) · แก้ overflow ของ `UpdateProgress.percent` · `UpdateProvider` ทิ้งชื่อคอลัมน์ที่มองไม่เห็น (`isBlankColumn`) · ปุ่มแนวตั้งบนแท็บเล็ตเป็นแคปซูลกะทัดรัด (`UiScale.verticalButtonWidthSpec`) · คำนวณขนาดตัวอักษรป๊อปอัปใหม่ทันทีเมื่อเปลี่ยนขนาดฟอนต์ (`refitActiveDialogText`) · นาฬิกานับถอยหลังจำกัดที่ 1.2× · `GlassDock` ค้นหา AccessibilityManager แบบ null-safe**
> - **ตัวแยกวิเคราะห์และความปลอดภัย**: `JsonParser.string()` ของ `AppUpdater` ปฏิเสธอักขระควบคุมดิบที่ไม่ได้ escape ในสตริง (U+0000..U+001F, `control char in string`) ตาม RFC 8259 `DiagnosticLog.redactSensitive` ปิดบังบล็อกกุญแจส่วนตัว PEM (RSA · EC · OPENSSH · ENCRYPTED · PGP รวมถึงบล็อกที่ถูกตัดจนถึงท้ายค่า) เป็น `[redacted]` ก่อน และการตัดที่ 80 หน่วยใน `text()` ไม่แยกคู่ surrogate ของอีโมจิ `UpdateProgress.percent` ไม่ overflow จาก `done * 100` เป็น 0% อีกต่อไปเมื่อจำนวนไบต์มหาศาล และ `sanitizeProjection` ทิ้งชื่อคอลัมน์ที่มีแต่ NBSP · ช่องว่างเต็มความกว้าง · BOM · อักขระกว้างศูนย์ (`isBlankColumn`) `summarizeBody` ตัด surrogate ที่ไม่มีคู่ และลบเฉพาะ `**` กับ backtick โดยคง `_` และ `-` ในชื่อสถานี/เส้นทางไว้
> - **เก็บงาน UI**: ปุ่มแนวตั้งในการ์ด/ป๊อปอัปบนแท็บเล็ตใช้ `UiScale.verticalButtonWidthSpec` เป็นแคปซูลกะทัดรัด (`WRAP_CONTENT`) ส่วนมือถือคงเต็มความกว้าง เมื่อเปลี่ยนขนาดฟอนต์หรือความหนาแน่นของระบบขณะเปิดป๊อปอัป `onConfigurationChanged` เรียก `refitActiveDialogText()` เพื่อคำนวณใหม่ที่ขีดจำกัด 1.25× และวัดหน้าต่างใหม่ นาฬิกานับถอยหลังก็จำกัดที่ 1.2× (32→38.4sp) และการค้นหา `AccessibilityManager` ของ `GlassDock` เป็น null-safe
> - **ตรวจสอบ**: `sh tests/run-tests.sh` (**3616 รายการ**), `zipalign -c 4`, `apksigner verify` (v3 เท่านั้น คีย์เดิม), `aapt dump badging` (versionCode 23, สิทธิ์ 8 รายการ) · APK `NextStop-0.1.13.apk` (584,859 bytes · SHA-256 `b1be568e…32e94f0`)

> **v0.1.12 — ตรวจสอบขนาดปุ่มและตัวอักษรป๊อปอัปทั้งหมด (`UiScale`) · หัวป๊อปอัป 17sp · เนื้อหา 14sp · ปุ่ม 14sp/40dp · ระยะขอบ 20dp · ปุ่ม 50→40dp, ปุ่มย่อย 44→36dp, ชิป 44→36dp · จำกัดการขยายฟอนต์ 1.25×/1.2× · แถวปุ่มแนวนอนสูงสุด 420dp (`CappedRow`)**
> - **รายงาน**: "ปุ่มใหญ่เกินไป และตัวอักษรในป๊อปอัปอัปเดตใหญ่จนอ่านไม่เห็น" → ตรวจสอบด้วยเมทริกซ์ โทรศัพท์ 360×640dp · แท็บเล็ตแนวนอน 960×540dp และ 800×480dp × มาตราฟอนต์ 1.0~2.0× × ความหนาแน่น 1.0~3.0 แล้วแก้ไข
> - **โมเดลขนาด `UiScale` (Java ล้วน)**: หน้า 22/18/16/14/12/11sp · หัวป๊อปอัป **17** · เนื้อหา **14** · ปุ่ม **14** · ข้อผิดพลาด 13sp · ปุ่ม **40dp** · ปุ่มย่อย **36dp** · ชิป **36dp** · ช่องกรอก 44dp · กว้างขั้นต่ำ 48dp · ระยะห่าง 8dp · ขอบป๊อปอัป **20dp** (ความกว้างภายใน 272→288dp) · แถวปุ่มแนวนอนสูงสุด **420dp** (`CappedRow` ไม่ยืดเต็มการ์ดบนแท็บเล็ตอีกต่อไป) · มาตราฟอนต์ของระบบมีผลถึง 1.25 เท่าในป๊อปอัป และ 1.2 เท่าในปุ่ม (`Views.cappedText` · `sizeDialogText`, `COMPLEX_UNIT_PX`)
> - **ป๊อปอัปอัปเดต**: สรุปรีลีสถูกตัดตาม `UiScale.popupSummaryLimit` (กว้าง · สูง · มาตราฟอนต์) — โทรศัพท์ประมาณ 320 ตัวอักษร · 1.25 เท่า 192 ตัวอักษร · แท็บเล็ตสูงสุด 480 ตัวอักษร (เลิกใช้ 700 ตัวอักษรคงที่) และบรรทัดความคืบหน้าจำกัด 1.2 เท่า · 360×640dp@1.0: ส่วนคงที่ 177dp, เลื่อน 367dp · 960×540dp@1.0: 129dp, 330dp · 800×480dp@1.0: เลื่อน 279dp
> - **แก้ไขจากการตรวจสอบ**: หัวกลุ่มตั้งค่าพับได้ 6 กลุ่ม ใช้ 14sp และตัดขึ้นบรรทัดใหม่ 2 บรรทัดที่ 360dp (ไม่ถูกย่อด้วย "…" อีกต่อไป) สรุป 11sp ความสูงแถว 52dp · `AppUpdater.summarizeBody` ข้ามเส้นแบ่งตาราง (`|---|---|`) และเส้นคั่น (`---`) และรวม `| a | b |` เป็น `a · b` · `UpdateProgress.format` จำกัดค่าที่รับเกินยอดรวมให้เท่ายอดรวม
> - **ตรวจสอบ**: `sh tests/run-tests.sh` (**3550 รายการ**), `zipalign -c 4`, `apksigner verify` (v3 เท่านั้น คีย์เดิม), `aapt dump badging` (versionCode 22, สิทธิ์ 8 รายการ) · APK `NextStop-0.1.12.apk` (584,859 bytes · SHA-256 `bc669027…ab7d2b6`)

> **v0.1.11 — หน้าตั้งค่าจัดกลุ่มพับได้ 6 กลุ่ม (`SettingsGroups`) · แถบล่างซ่อนอัตโนมัติและความเร็วแอนิเมชัน (`DockMotion`) · ปิดบังโทเคน (`SecretMask`) · บันทึกวินิจฉัย (`DiagnosticLog`) · ความคืบหน้าอัปเดตและตรวจ `.part` (`UpdateProgress`·`downloadVerified`) · ตรวจสอบสำรองข้อมูลเข้มงวด (`validateForApply`)**
> - **ปรับหน้าตั้งค่า**: แท็บตั้งค่าแบ่งเป็น 6 กลุ่มพับได้ (ทริกเกอร์ Shortcuts · การแจ้งเตือน · GPS · หน้าจอ · แถบล่าง · อัปเดต/ข้อมูลแอป) เริ่มต้นพับทั้งหมด เปิดทีละกลุ่ม แสดงสรุปค่าจริงด้านขวา และคงสถานะเปิดเมื่อหมุนจอหรือเปลี่ยนธีม (การ์ดตั้งค่าเดิมทั้งหมดยังอยู่ครบ)
> - **ความสะดวกและความปลอดภัย**: สวิตช์ซ่อนแถบล่างอัตโนมัติและความเร็ว 0.5×~2.0× (`DockMotion`) ปิดบังโทเคน Webhook และ URL ทริกเกอร์เป็นค่าเริ่มต้น + แสดง/ซ่อน + คัดลอกค่าเต็มอย่างปลอดภัย (`SecretMask`) ยืนยันก่อนสร้างโทเคนใหม่ ส่งออกบันทึกวินิจฉัยที่ปิดบังโทเคน·URL·พาธ (`DiagnosticLog`) ความคืบหน้าดาวน์โหลดอัปเดต (`XX% · X.X / Y.Y MB` หรือแถบไม่ระบุเมื่อไม่ทราบขนาด) + ตรวจขนาด·SHA-256·ความสมบูรณ์ APK ของ `.part` ก่อนแทนที่แบบอะตอมมิก + [ลองอีกครั้ง] (`UpdateProgress`·`AppUpdater.downloadVerified`) ตรวจ schema·ชนิด·ช่วงของไฟล์สำรองพร้อมระบุฟิลด์ที่ผิด (`routes[0].boardingStop`) และไม่มีการนำไปใช้บางส่วน (`BackupCodec.validateForApply`)
> - **แก้จากการตรวจสอบทุกปุ่ม**: แสดงการล็อกธีมระหว่างอัปเดต สถานะเลือกของ "N นาทีก่อน" วาดใหม่เมื่อสลับสวิตช์หยุดวิดีโอ ไม่รีสตาร์ตเซิร์ฟเวอร์เมื่อบันทึกพอร์ตเดิม สโคปเริ่มต้นด่วนกลับเป็นทั้งหมด (`QuickFilter.reconcileScope`) ยืนยันก่อนลบเส้นทางรถเมล์ที่บันทึกไว้
> - **ตรวจสอบ**: `sh tests/run-tests.sh` (**3403 รายการ**), `zipalign -c 4`, `apksigner verify` (v3-only คีย์เดิม), `aapt dump badging` (versionCode 21, สิทธิ์ 8 รายการ). APK `NextStop-0.1.11.apk` (580,763 bytes · SHA-256 `560e76cc…fcdeea`)

> **v0.1.10 — แก้ข้อความในป๊อปอัปอัปเดตหายบนแท็บเล็ตแนวนอน: คำนวณความสูงพื้นที่เลื่อนของไดอะล็อกโดยตรง (`CappedScrollView`·`DialogFit.scrollMaxHeightPx`) · ข้อความไดอะล็อกทึบแสงเสมอ (`dialogTextColor`)**
> - **แก้แล้ว — ข้อความเนื้อหาป๊อปอัปอัปเดตหายไปในโหมดแนวนอนบนแท็บเล็ต**: `DialogBox.onMeasure` ของ v0.1.9 กำหนด `height=0, weight=1` ให้เนื้อหาที่เลื่อนได้และสลับแก้ `lp.weight`/`lp.height` ระหว่างการวัด ทำให้พื้นที่เลื่อนหุบเป็น 0 px ในหน้าต่างแนวนอนที่เตี้ย ตอนนี้เนื้อหาที่เลื่อนได้เป็น `CappedScrollView` (weight 0 · `WRAP_CONTENT`, ไม่แก้ LayoutParams ระหว่างวัด) และ `DialogBox` วัดส่วนคงที่ (ระยะขอบ+หัวเรื่อง+บรรทัดข้อผิดพลาด+แถวปุ่ม) ที่ความสูงตามธรรมชาติก่อน แล้วให้งบ (`DialogFit.measureCapPx` ของ 85% ความสูงที่ใช้ได้ หรือความสูงหน้าต่าง) ลบส่วนคงที่ผ่าน `DialogFit.scrollMaxHeightPx` (เหลือ 72dp เป็นพื้นเมื่อไม่มีที่ว่าง — ไม่มีทางเป็น 0 px)
> - **ข้อความทึบแสง · วัดใหม่เมื่อหมุน**: `trackDialogText` ระบายสีผ่าน `dialogTextColor` (`ink | 0xFF000000`) คอนทราสต์ AA ≥ 4.5:1 บนพื้นไดอะล็อกสว่าง (#FFFFFF/#EEF2F7) และมืด (#101010/#1E2024) และหลังหมุน `resizeActiveDialog` ตั้งความกว้างใหม่แล้วเรียก `requestLayout()` บน decor view เพื่อคำนวณขีดจำกัดการเลื่อนใหม่
> - **ตรวจสอบ**: `sh tests/run-tests.sh` (**3228 รายการ**), `zipalign -c 4`, `apksigner verify` (v3-only คีย์เดิม), `aapt dump badging` (versionCode 20, สิทธิ์ 8 รายการ). APK `NextStop-0.1.10.apk` (564,379 bytes · SHA-256 `88dcc073…848e1e`)
> - **ก่อนหน้า (v0.1.9, versionCode 19)**: ระยะขอบแป้นพิมพ์ (IME) · เพดานความสูงไดอะล็อก 85% (`DialogFit`·`DialogBox`) · `parsePreMinutes` · `NOTI_PRE_ID` · ชื่อคู่มือ Shortcuts
> **v0.1.9 — ตรวจหน้าจอและข้อผิดพลาดจากการใช้งานจริง: ระยะขอบแป้นพิมพ์ (IME) (`DialogFit.frameBottomPadding`) · จำกัดความสูงไดอะล็อก 85% (`DialogFit`·`DialogBox`) · ตรวจช่วง N นาทีก่อน (`parsePreMinutes`) · ล้างการแจ้งเตือนล่วงหน้าที่ค้าง (`NOTI_PRE_ID`) · ชื่อเมนูแนะนำ Shortcuts**
> - **ปรับปรุงใช้งานจริง — แป้นพิมพ์ไม่บังช่องกรอกอีกต่อไป**: Android 11+ edge-to-edge เว้นด้านล่างตาม `WindowInsets.Type.ime()` และซ่อนแถบนำทางลอยด้านล่างขณะแป้นพิมพ์เปิด เพิ่ม `adjustResize` ให้ `MainActivity`
> - **ไดอะล็อกทั้ง 4 แบบเป็นความสูงสูงสุด 85% + เนื้อหาที่เลื่อนได้ + ปุ่มล่างตรึง (`DialogFit`, `MainActivity.DialogBox`)**: ไดอะล็อกชื่อเล่น สำรอง JSON และข้อมูล ไม่มีปุ่มหลุดออกจอ และเลิกใช้ `heightPixels * 0.86` ของไดอะล็อกเส้นทาง ตั้ง `SOFT_INPUT_ADJUST_RESIZE | SOFT_INPUT_STATE_HIDDEN` และคำนวณความกว้างใหม่เมื่อหมุนจอ (`resizeActiveDialog`)
> - **ข้อผิดพลาดที่พบและแก้**: บันทึก N นาทีก่อนเปลี่ยน 0→1 / 31+→30 เงียบ ๆ และบันทึกช่องว่างซ้ำ → ปฏิเสธด้วย `AlightSettings.parsePreMinutes` (ASCII 1–30) พร้อมคำแนะนำ; แก้ไขเส้นทางแล้วช่องเวลาว่างกลายเป็น 20 นาที → เก็บค่าเดิม; แก้ไขเส้นทางแล้ว `alertBefore` เป็น 0 → เก็บค่าเดิม; การแจ้งเตือนล่วงหน้าค้างหลังแจ้งลงรถ → ล้าง (`NOTI_PRE_ID`, `clearNotifications`); คู่มือ Shortcuts 5 ขั้นใช้ชื่อเมนูภาษาเกาหลีจริง (`자동화`·`도착`·`URL의 내용 가져오기`·`실행 전에 묻기`→`묻지 않음`); ซ่อน [별칭 지우기] เมื่อไม่มีชื่อเล่น; ปุ่มอัปเดตแสดงขั้นตอนปัจจุบัน
> - **ตรวจสอบ**: `sh tests/run-tests.sh` (JVM + ซ็อกเก็ตจริง + HTTP stub, **3154 รายการ**), `zipalign -c 4`, `apksigner verify` (v3-only คีย์เดิม), `aapt dump badging` (versionCode 19, สิทธิ์ 8 รายการ) README 6 ภาษา (เกาหลีก่อน) APK `NextStop-0.1.9.apk` (564,379 bytes · SHA-256 `91e982ae…749e3`)
> - **รุ่นก่อนหน้า (v0.1.8, versionCode 18)**: ตรวจการเปลี่ยนแปลงสำรองด้วยลายนิ้วมือเนื้อหา SHA-256 (`backupSignature`) · ถอดรหัสอักขระอ้างอิงตัวเลข HTML5 (`decodeNumericRefs`) · สถานะ TalkBack ของชิปภูมิภาคในไดอะล็อก (`styleDialogChip`) · คำแนะนำเมื่อกรอกเลข 17–18 หลัก
> **v0.1.8 — ตรวจการเปลี่ยนแปลงสำรองด้วยลายนิ้วมือเนื้อหา SHA-256 (`backupSignature`) · ถอดรหัสอักขระอ้างอิงตัวเลข HTML5 (`decodeNumericRefs`) · สถานะ TalkBack ของชิปภูมิภาคในไดอะล็อก (`styleDialogChip`) · คำแนะนำเมื่อกรอกเลข 17–18 หลัก**
> - **การปรับปรุงใช้งานจริง — ตรวจการเปลี่ยนแปลงสำรองด้วยลายนิ้วมือเนื้อหา SHA-256 (`BackupCodec.backupSignature`, `BackupStamp`)**: บันทึกการสำรอง JSON ล่าสุดเก็บลายนิ้วมือ SHA-256 64 หลักของเนื้อหาที่ส่งออก แม้จำนวนเส้นทาง/รายการโปรด/ล่าสุด/ชื่อเล่นเท่าเดิม แต่แก้บันทึก ป้าย สถานะรายการโปรด หรือชื่อเล่น ข้อความบนการ์ดจะเปลี่ยนเป็น `이후 변경됨 — 다시 백업하세요` สแตมป์ 5 ช่องแบบเก่าที่ไม่มีลายนิ้วมือยังใช้กฎนับจำนวน
> - **การแก้ไขจากการตรวจสอบเชิงลึก (ทำซ้ำ + การทดสอบถดถอย)**: `AppUpdater.parseReleaseMetaTag` ถอดรหัสอ้างอิงอักขระตัวเลข HTML5 ในค่าแอตทริบิวต์ (`decodeNumericRefs`) ทำให้ `href="/releases&#47;tag&#47;v0.1.8"` และ `rel="canon&#105;cal"` ใช้ได้เหมือน HTML5 (`&#0;` · ตัวแทน · `> 0x10FFFF` → `U+FFFD`; C1 0x80–0x9F → windows-1252; รอบเดียว) `MainActivity.styleDialogChip` อัปเดตสถานะ TalkBack (`setSelected` + `contentDescription`) เมื่อสลับชิปภูมิภาค `BackupFiles.suggestedName` จำกัด epoch 17–18 หลักที่ `MAX_AT_MS` และช่องเวลาที่คาดหมาย / N นาทีก่อน แจ้งเตือนเมื่อกรอกเลข 17–18 หลักผิดแทนที่จะทิ้งเงียบ ๆ
> - **ตรวจสอบ**: `sh tests/run-tests.sh` (JVM + ซ็อกเก็ตจริง + HTTP stub, **3071 รายการ**), `zipalign -c 4`, `apksigner verify` (v3-only คีย์เดิม), `aapt dump badging` (versionCode 18, สิทธิ์ 8 รายการ) README 6 ภาษา (เกาหลีก่อน)
> - **รุ่นก่อนหน้า (v0.1.7, versionCode 17)**: ป้ายสถานะการแจ้งเตือนลงรถ (`badgeWarning`) · การเข้าถึงชิปเลือก (`a11y_chip_selected`) · สถานะเปิดแท็ก HTML5 (`isAsciiAlpha`) · เปรียบเทียบตัวพิมพ์เฉพาะ ASCII (`asciiEqualsIgnoreCase`) **รุ่นก่อนหน้า (v0.1.6, versionCode 16)**: ชุดโทเคน `rel` หลายตัว (`relHasCanonical`) · ตัวอย่างทดสอบแจ้งเตือน (`previewLine`/`testOutcome`) · วาดใหม่เมื่อกลับมา (`needsResumeRender`) **รุ่นก่อนหน้า (v0.1.5, versionCode 15)**: `attrStep` · U+2028/U+2029 · `Lang.format` · `BackupStamp`
> **v0.1.7 — ป้ายสถานะการแจ้งเตือนลงรถ (`badgeWarning`) · การเข้าถึงชิปเลือก (`a11y_chip_selected`) · สถานะเปิดแท็กของ HTML5 (`isAsciiAlpha`) · ชื่อแท็ก HTML5 ทั้งหมด · เปรียบเทียบตัวพิมพ์เฉพาะ ASCII (`asciiEqualsIgnoreCase`)**
> - **การปรับปรุงใช้งานจริง — ป้ายสถานะการแจ้งเตือน + การเข้าถึงชิปเลือก (`AlertMode.badgeWarning`, `MainActivity.alertModeBadge`, `Lang` `a11y_chip_selected`)**: หัวการ์ด `ALERT ACTIONS` และ `TEST` แสดงป้ายโหมดแจ้งเตือนปัจจุบัน (`소리 + 진동` / `진동만` / `진동만 · 권한 없음` / `무음`) และเปลี่ยนเป็นสีเตือนเมื่อเป็นโหมดเงียบหรือไม่มีสิทธิ์แจ้งเตือน `choiceChip` (ชิประยะเริ่มต้นเร็ว เส้นทาง ตัวกรองรถเมล์ ชิปเลือก) ประกาศสถานะที่เลือกให้ TalkBack เป็น `전체 (선택됨)`
> - **การแก้ไขจากการตรวจสอบเชิงลึก (ทำซ้ำ + การทดสอบถดถอย)**: `AppUpdater.readHtmlTag` ตามสถานะเปิดแท็กของ HTML5 ทำให้ `<` ที่หลง (`<3 <link rel="canonical" …>`, `<<`, `< b`) ไม่กลืนลิงก์ canonical ข้างหลังอีก (`isAsciiAlpha`) และ `parseReleaseMetaTag` ตัดสิน `<link`/`<meta` ด้วยชื่อแท็ก HTML5 ทั้งหมดจนถึงช่องว่าง `/` หรือ `>` การเปรียบเทียบชื่อแท็ก ชื่อแอตทริบิวต์ `rel` และ meta `property`/`name` ใช้ `asciiEqualsIgnoreCase` ที่พับเฉพาะ ASCII สัญลักษณ์ Kelvin (U+212A) และ ı/İ ตุรกีจึงไม่ถูกพับเป็น `href` · `property` · `canonical` ทดสอบถดถอย `<!--`·`<![CDATA[`·`<?` ในค่าของแอตทริบิวต์ 18 แบบ การเปิดแท็ก 9 แบบ ชื่อแท็ก/การพับ 13 แบบ และตรวจซ้ำ `TriggerServer` U+2028/U+2029/C1/เลขเต็มความกว้าง, `BackupStamp`, `BackupFiles` NOFOLLOW และ `.part` ฮาร์ดลิงก์
> - **ตรวจสอบ**: `sh tests/run-tests.sh` (JVM + ซ็อกเก็ตจริง + HTTP stub, **3071 รายการ**), `zipalign -c 4`, `apksigner verify` (v3-only คีย์เดิม), `aapt dump badging` (versionCode 17, สิทธิ์ 8 รายการ) README 6 ภาษา (เกาหลีก่อน)
> - **รุ่นก่อนหน้า (v0.1.6, versionCode 16)**: ชุดโทเคน `rel` หลายตัวของ HTML5 (`relHasCanonical`) · งบความยาวแท็กแบบ code point · อักขระควบคุม C1 · ตัวอย่างทดสอบการแจ้งเตือนลงรถ (`previewLine`/`testOutcome`) · วาดใหม่เมื่อกลับมา (`needsResumeRender`) · เสริม TOCTOU · ขีดจำกัดปี 4 หลัก `MAX_AT_MS` **รุ่นก่อนหน้า (v0.1.5, versionCode 15)**: เครื่องจักรสถานะแอตทริบิวต์ HTML5 (`attrStep`) · U+2028/U+2029 · `Lang.format` · `BackupStamp` **รุ่นก่อนหน้า (v0.1.4, versionCode 14)**: ไฮไลต์สถานะคัดลอก URL ของทางลัดสำเร็จ (`CopyNote`) · กำหนดเวลาระบายรวม 150 ms (`DRAIN_DEADLINE_MS`) · หยุดสตรีมที่คืน 0 หลัง 64 ครั้ง (`HTML_ZERO_READ_LIMIT`) **รุ่นก่อนหน้า (v0.1.3, versionCode 13)**: `SafePrefs` · ป้องกัน symlink ของ APK · กำหนดเวลา `REQUEST_DEADLINE_MS` 5 วินาที · `CountdownNote` **รุ่นก่อนหน้า (v0.1.2, versionCode 12)**: `AlertMode` · Host/Origin 403 · HTML5 `--!>` คอมเมนต์ **รุ่นก่อนหน้า (v0.1.1)**: การตรวจสอบการตั้งค่า Shortcuts (`ShortcutCheck`) · แก้ปัญหาแจ้งล่วงหน้าของช่วงสั้นดังหลังขึ้นรถทันที

## แท็บและส่วนต่างๆ

| แท็บ | ส่วน | หน้าที่ |
| --- | --- | --- |
| **รถไฟฟ้า** | `RIDE` · `LINE` · `STATION` | **เริ่มต้นเร็ว** (เดินทางล่าสุด · ★รายการโปรด · ค่าที่ตั้งไว้, เริ่มด้วยแตะเดียว · ↔ ย้อนกลับ · **✎ ชื่อเล่น**, **ค้นหาเร็ว·ตัวกรอง** (ชื่อเล่น·สถานีตรงบางส่วน, ทั้งหมด/★รายการโปรด/ล่าสุด)), การนับถอยหลังที่กำลังทำงาน (เวลาที่เหลือ จำนวนสถานี **เวลาถึง HH:MM** **ปรับ ±1 นาที/±2 นาที** หยุดชั่วคราว/ทำต่อ/ยกเลิก), 7 สาย 166 สถานี: รถไฟฟ้าปูซานสาย 1–4, สายดงแฮ (부전–태화강), รถไฟฟ้ารางเบาปูซาน–คิมแฮ และสายยังซาน (노포–북정, **เปิด 2026-12-31**; ส่วนต่อขยาย양산중앙ของสาย 2 ก็แสดงว่าเปิดเร็วๆ นี้) แตะสถานีขึ้นรถแล้วแตะสถานีลงรถ, [↔ สลับต้นทาง/ปลายทาง], **ความเร็วต่อสาย·ข้อมูลเปลี่ยนสาย**, ค้นหาสถานีทุกสาย |
| **รถเมล์** | `MY ROUTES` · `CURATED` · `REALTIME API` | เส้นทางของฉัน (เพิ่ม/แก้ไข/ลบ, บันทึกถาวร, กันซ้ำ, **ค้นหาเส้นทางของฉัน** (เลขสาย·ป้าย·ประเภท·บันทึกตรงบางส่วน)), เส้นทางคัดสรร 15 เส้น + ตัวกรอง **ทั้งหมด / ปูซาน / ยังซาน / ระหว่างเมือง** + **ค้นหาเลขสาย·ชื่อป้าย** (ตรวจสอบ 2026-12-26 รวมรถระหว่างเมือง 노포 → 통도사신평/석계 และหมายเหตุว่าไม่มีรถระหว่างเมืองตรง 노포 ↔ ตัวเมืองยังซาน), เฉพาะรถเมล์เมืองไป-กลับ 10 เส้นมี **[↔ ย้อนกลับ]**, ช่องเก็บคีย์ API ของ portal ข้อมูลสาธารณะ (ยังไม่ได้เชื่อมต่อแบบเรียลไทม์), **สำรอง/กู้คืน JSON** (คัดลอกสำรอง · วางเพื่อกู้คืน · **ส่งออกเป็นไฟล์ · นำเข้าจากไฟล์** (SAF, ไม่เพิ่มสิทธิ์, สูงสุด 4MB) · รวม/เขียนทับ · schema 1 · สูงสุด 2MB · ข้อผิดพลาดละเอียด) |
| **เชื่อมต่อและตั้งค่า** | `TRIGGER` · `ALERT` · `GPS` · `THEME` · `GLASS` · `ICON` · `UPDATE` · `APP` | เซิร์ฟเวอร์เว็บฮุกสำหรับ iPhone Shortcuts (พอร์ต + โทเคนลับเฉพาะเครื่อง + URL สำหรับคัดลอก + **ตัวช่วย URL ของ Shortcuts** (เลือกจุดลงรถด่วน·แจ้งเตือนล่วงหน้า → ดูตัวอย่าง URL สมบูรณ์และคัดลอก) + คู่มือเกาหลี 5 ขั้นตอน, แสดงสาเหตุที่เริ่มไม่สำเร็จ), หยุดวิดีโอ / สั่นและป๊อปอัป / **รูปแบบการสั่นตอนถึง** (มาตรฐาน·แรง·ยาว·สั้น) / **เสียงแจ้งเตือน** / แจ้งเตือนล่วงหน้า (ก่อน 1–2 สถานี หรือ N นาที), `[ทดสอบแจ้งเตือนลงรถ + หยุดวิดีโอ]`, สถานะ GPS (ล็อกบนอุปกรณ์ไม่มี GPS), ธีมอัตโนมัติ/สว่าง/มืด, แถบเลื่อนความโปร่งใส Liquid Glass 2 แถบ (ด็อกและบัตร 0–100%), ไอคอนแอป 5 แบบ, อัปเดตในแอป (GitHub `WaraGe/NextStop`, ตรวจ SHA-256), **ข้อมูลแอป · การตรวจวินิจฉัย** (เวอร์ชัน·สิทธิ์ 8 รายการ·166 สถานี·15 เส้นทาง·เส้นทางของฉัน **ป้ายสรุป**) |

## กฎการออกแบบ

- **พื้นหลังสีกลางทึบสีเดียวเท่านั้น**: สว่าง `#F5F6F8`, มืด `#0E1014` ไม่มีไล่สี ไม่มีวงแสง ไม่มีพื้นหลังย้อมสี
- **กรอบ Liquid Glass** แบบเดียวกับ PadFont/PadCTS: ด็อกลอยด้านล่าง, แถบเลื่อน `dock_glass_pct` / `card_glass_pct` (0% ทึบ → 100% กระจกใส), เงาวาดเฉพาะด้านนอกกระจก
- **กล่องโต้ตอบทึบเสมอ** (`GlassOpacity.DIALOG_PERCENT = 0`) ไม่ขึ้นกับแถบเลื่อนทั้งสอง
- แถบเลื่อนใช้ `SeekBar` ของแพลตฟอร์ม (ในหน้าจอเลื่อนจะยอมให้ปัดแนวตั้งเลื่อนหน้า และเริ่มลากเฉพาะเมื่อเกินระยะสัมผัส) แถบներըหนา 8 dp (`GlassSliderTrack`)
- หัวข้อส่วนชัดเจน หนึ่งบัตรหนึ่งหน้าที่ เป้าสัมผัส ≥ 44–48 dp ปุ่มเรียงแนวตั้งในหน้าต่างแคบ ไอคอนเลือกแบบตารางเท่ากันพร้อมเครื่องหมายถูก คอนทราสต์ตัวอักษรสว่าง/มืดผ่าน WCAG AA (4.5:1) ขึ้นไป

## สิทธิ์ (น้อยที่สุด)

`INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`,
`POST_NOTIFICATIONS`, `VIBRATE`, เสริม `ACCESS_FINE_LOCATION` (ขอเฉพาะเมื่อเปิด GPS),
`REQUEST_INSTALL_PACKAGES` (เฉพาะหน้าจอติดตั้งของอัปเดตในแอป)

ไม่มี `ACCESS_BACKGROUND_LOCATION`, `SYSTEM_ALERT_WINDOW`, สิทธิ์พื้นที่เก็บข้อมูล, root, Xposed/Zygisk
ไฟล์สำรองใช้ SAF (หน้าจอเลือกไฟล์ของระบบ) โดยไม่ต้องมีสิทธิ์เพิ่ม

## การสร้าง

ต้องใช้: JDK 17, Android SDK platform 35 + build-tools 35.0.0 (`aapt2`, `d8`, `zipalign`, `apksigner`) ไม่ใช้ Gradle

```bash
./build.sh                 # → nextstop-unsigned.apk (ใช้ ANDROID_HOME หรือ /workspace/.cache/toolchain/sdk)
sh tests/run-tests.sh      # ทดสอบหน่วย JVM บนเดสก์ท็อป (3228 การตรวจสอบ)
```

ลงนาม (APK Signature Scheme v3 เท่านั้น, minSdk 28):

```bash
set -a; . /workspace/nextstop-keystore/keystore.env; set +a
apksigner sign --ks "$NEXTSTOP_KEYSTORE" --ks-type JKS --ks-key-alias "$NEXTSTOP_KEY_ALIAS" \
  --ks-pass env:NEXTSTOP_STORE_PASS --key-pass env:NEXTSTOP_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out NextStop-0.1.10.apk nextstop-unsigned.apk
```

keystore สำหรับรุ่นอยู่ นอก repository ที่ `/workspace/nextstop-keystore/` (ห้าม commit `*.jks` หรือ `keystore.env`)
SHA-256 ของใบรับรอง: `1388fdf8eb952390812d4a30ff7d79f1005c4764c6921c3809973ec0f6b38219`

## โครงสร้างโปรเจกต์

```
AndroidManifest.xml        package dev.warage.nextstop · <activity-alias> ไอคอน 5 แบบ
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/nextstop/
  MainActivity.java        UI Liquid Glass 3 แท็บ (ค้นหาเริ่มต้นเร็ว · ย้อนกลับ · เวลาถึง · ค้นหารถเมล์ · เสียงแจ้งเตือน · ตัวช่วย URL ของ Shortcuts · ไฟล์สำรอง SAF v0.0.9 · ป้ายสรุปข้อมูลแอป · ระบายสีกล่องโต้ตอบทันที v0.1.0) · shortcut URL copy highlight v0.1.4 · v0.1.7 alertModeBadge header badge + choiceChip a11y
  QuickFilter.java         ค้นหาเร็ว·ตัวกรองช่วงเดินทางล่าสุด·โปรด (ชื่อเล่น·สถานี·สาย) และเส้นทางที่บันทึก (เลขสาย·ป้าย·บันทึก) — pure Java (v0.0.8)
  NextStopService.java     foreground service: TriggerServer + RideCountdown + GPS (elapsedRealtime แบบ monotonic)
  AlightRunner.java        หยุดสื่อ + สั่น (รูปแบบที่เลือก) + แจ้งเตือน + เหตุการณ์ในแอป (ช่องทางมีเสียง/เงียบ)
  AndroidMediaOutput.java  KEYCODE_MEDIA_PAUSE + สำรอง audio focus ชั่วคราว + isMusicActive
  MetroData.java           เส้นทางและสถานีรถไฟฟ้าปูซาน/ยังซาน · ความเร็วต่อสาย · ข้อมูลเปลี่ยนสาย (gen_metro.py)
  BusData.java             เส้นทางรถเมล์คัดสรรปูซาน/ยังซาน/ระหว่างเมือง + ค้นหา (v0.0.3)
  BusRoute/RouteCodec/RouteStore.java  โมเดล (สำเนาย้อนกลับ), codec แบบ percent, ที่เก็บกู้คืนเมื่อเสียหาย
  RideBook.java            ล่าสุด · ★รายการโปรด · ค่าที่ตั้งไว้ · ชื่อเล่นช่วงเดินทาง · นำเข้าสำรอง (v0.0.2, เสริม v0.0.3~v0.0.6)
  BackupCodec.java         codec สำรอง/กู้คืน JSON (เส้นทาง · การเดินทาง · ชื่อเล่น, schema 1, รวม/เขียนทับ, เฉพาะสมาชิกระดับบนสุด · ลึก 64 v0.0.9, \uXXXX เข้มงวด · ส่งออกได้ผลซ้ำเหมือนเดิม v0.1.0) — pure Java (v0.0.6) · v0.1.5 U+2028/U+2029 cleanup · strict ASCII string numbers
  BackupFiles.java         ตัวช่วยส่งออก/นำเข้าไฟล์สำรอง SAF (ชื่อไฟล์แนะนำ · เพดาน 4MB · UTF-8 เข้มงวด) — pure Java (v0.0.9) · v0.1.2 symlink/0-byte-stream guard · v0.1.4 NOFOLLOW_LINKS open
  AppSummary.java          ป้ายสรุปข้อมูลแอป·การตรวจวินิจฉัยหนึ่งบรรทัดและข้อความสรุปการส่งออกสำรอง — pure Java (v0.1.0)
  ShortcutCheck.java       การตรวจสอบการตั้งค่าเว็บฮุก Shortcuts (เซิร์ฟเวอร์·โทเคน·ที่อยู่ LAN·สิทธิ์แจ้งเตือน ป้าย 4/4 กล่องสรุปและวิธีแก้) — pure Java (v0.1.1)
  AlertMode.java           บรรทัดสถานะการแจ้งเตือนปลายทาง (เสียง+สั่น / สั่นเท่านั้น / ปิดเสียง / เงียบ / ไม่มีสิทธิ์) — pure Java (v0.1.2) · v0.1.7 badgeWarning header badge
  CountdownNote.java       บรรทัดปรับเวลาระหว่างนั่งและแถบความคืบหน้าตามเวลารวมที่ปรับแล้ว — pure Java (v0.1.3)
  CopyNote.java            ไฮไลต์สถานะคัดลอก URL ของทางลัดสำเร็จ (`✓ URL 복사됨 · ที่อยู่ · ป้าย · แจ้งล่วงหน้า`, ปุ่ม `✓ 복사됨`, คอลเอาต์การ์ดตรวจสอบ) — pure Java (v0.1.4)
  BackupStamp.java         บรรทัดเวลาสำรอง JSON ล่าสุด + จำนวนตอนนั้น (คำบรรยายการ์ดสำรอง, เหมือนเดิม/เปลี่ยนแปลง) และการเข้ารหัสที่เก็บ — Java ล้วน (v0.1.5)
  SafePrefs.java           ตัวช่วยอ่าน SharedPreferences ตามชนิดจากสแนปช็อต getAll() — pure Java (v0.1.3)
  VibrationChoice.java     รูปแบบการสั่นตอนถึง 4 แบบ (มาตรฐาน·แรง·ยาว·สั้น) — pure Java (v0.0.4)
  ClockText.java           เวลาถึงโดยประมาณ HH:MM (v0.0.2)
  RideCountdown.java       สถานะการนับถอยหลัง (แจ้งล่วงหน้า / ลงรถ / หยุดชั่วคราว / ยกเลิก; หยุดชั่วคราวไม่มีเหตุการณ์)
  TriggerServer/UrlBuilder.java  เว็บฮุก HTTP ในเครื่อง + escape URL (16 การเชื่อมต่อ → 503, MessageDigest.isEqual) · v0.1.2 Host/Origin 403 · TE 400 · `Connection: close` drain · v0.1.3 `REQUEST_DEADLINE_MS` 5s deadline · async 503 reject · v0.1.4 DRAIN_DEADLINE_MS total drain · 503 reject tracking · ASCII hex · v0.1.5 U+2028/U+2029 label cleanup
  MediaPause/GpsSupport/RideCountdown/AlightSettings/Palette.java  แกน pure Java (ทดสอบหน่วย)
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...  กรอบ Liquid Glass ร่วม
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java  อัปเดตในแอป (GitHub Releases + SHA-256; ลำดับความสำคัญ canonical/og:url, ตัวแยก sha256sum เข้มงวด, ล้าง APK เสียหาย/เก่า v0.0.8, ปฏิเสธแท็กที่ถูกงบตัด v0.0.9, ตรวจ \uXXXX 4 หลัก·ล้างเฉพาะคำนำหน้า NextStop- v0.1.0) · v0.1.2 HTML5 6-state comments `--!>` · CDATA `]]>` · DOCTYPE quotes · v0.1.3 symlink guards (isIntactApk · cleanupStaleApks · storeVerifiedApk · UpdateProvider) · v0.1.4 HTML_ZERO_READ_LIMIT zero-read stop · closed-quote prevSig · v0.1.5 attrStep HTML5 attribute state machine · linked updates dir refused · v0.1.7 HTML5 tag open/end tag open (isAsciiAlpha) · full tag name · asciiEqualsIgnoreCase
  IconChoice/LauncherIcons.java  ไอคอนแอป 5 แบบ
res/                       values(-night) สี/สไตล์, ไอคอนเวกเตอร์, mipmap 5 ชุด
tests/                     NextStopTest.java + run-tests.sh
tools/                     make_icons.py (ไอคอน 5 ชุด), gen_metro.py + data/stations.json
docs/SOURCES.md            แหล่งข้อมูล วันที่ตรวจสอบ และข้อจำกัดที่ทราบ
docs/BENCHMARK.md          การเปรียบเทียบแอปแจ้งเตือนลงรถและการปรับปรุงที่นำมาใช้ (v0.0.6)
docs/releases/             บันทึกรุ่นแต่ละเวอร์ชัน
```

## ข้อมูลและความซื่อสัตย์

รายชื่อสถานีรถไฟฟ้ามาจากตารางสถานีในวิกิพีเดียภาษาเกาหลีของแต่ละสาย สถานะการเปิดสายยังซานและ양산중앙 ของสาย 2 (2026-12-31) อ้างจากประกาศของ부산교통공사/เมืองปูซานที่รายงานเมื่อ 2026-12-11 ถึง 24 เวลาที่คาดเป็นค่าประมาณจากเวลาวิ่งเต็มสายที่เผยแพร่ แปลงเป็นความเร็วเฉลี่ยต่อสาย (สาย 1 0.52 · สาย 2 0.51 · สาย 3 0.50 · สาย 4 0.52 · สายดงแฮ 0.84 · รางเบาปูซาน–คิมแฮ 0.60 · สายยังซาน 0.50 km/นาที) และไม่รวมเวลาเปลี่ยนสาย/รอรถ ข้อมูลเปลี่ยนสายมาจากธงเชื่อมต่อในตารางสถานีที่ตรวจความสมมาตรแล้ว และการเปลี่ยนสายโดยไม่ผ่านประตูที่ 노포·양산중앙 ของสายยังซานมาจากประกาศ부산교통공사 2026-12-24 ตัวอย่างรถเมล์และรถระหว่างเมืองตรวจสอบเมื่อ 2026-12-26 จากแหล่งสาธารณะตามที่ระบุใน [docs/SOURCES.md](docs/SOURCES.md) ตารางเดินรถและค่าโดยสารเปลี่ยนได้ โปรดตรวจสอบข้อมูลทางการของผู้ให้บริการก่อนเดินทาง

สิ่งที่ยังไม่ได้ตรวจสอบบนอุปกรณ์จริงใน v0.1.10: **การแสดงผลจริงของป๊อปอัปอัปเดตบนแท็บเล็ตแนวนอน** (ความสูงและพฤติกรรมการเลื่อนของ `CappedScrollView`), การวัดใหม่เมื่อหมุนผ่าน `requestLayout`, และการแสดงข้อความทึบแสงของ `dialogTextColor` สิ่งที่ยังไม่ได้ตรวจสอบบนอุปกรณ์จริงใน v0.1.9: **ระยะขอบแป้นพิมพ์ (IME) การซ่อนแถบล่าง และผลของ `adjustResize`** การจำกัดความสูงไดอะล็อก 85% การคำนวณความกว้างใหม่เมื่อหมุนจอ และการวาด `SOFT_INPUT_ADJUST_RESIZE`/`STATE_HIDDEN` การล้างการแจ้งเตือนล่วงหน้าหลังแจ้งลงรถ สิ่งที่ยังไม่ได้ตรวจสอบบนอุปกรณ์จริงใน v0.1.8: **การตรวจการเปลี่ยนแปลงสำรองด้วยลายนิ้วมือ** (บรรทัดการ์ด `BackupStamp`·`backupSignature` จริง), **การถอดรหัสอ้างอิงตัวเลข HTML5** (ลิงก์ `&#47;` ใน HTML รุ่นจริงของ GitHub), การอ่านสถานะ TalkBack หลังสลับชิปภูมิภาคในไดอะล็อก และข้อความแจ้งเตือนเมื่อกรอกเลข 17–18 หลัก สิ่งที่ยังไม่ได้ตรวจสอบบนอุปกรณ์จริงใน v0.1.7: **ป้ายโหมดแจ้งเตือนบนหัวการ์ด** (`AlertMode.badgeWarning`·`alertModeBadge` การแสดงผลและสีเตือน), **การอ่านชิปเลือกของ TalkBack** (`a11y_chip_selected`), ขอบเขตการเปิดแท็ก/ชื่อแท็กใน HTML หน้ารุ่นจริงของ GitHub สิ่งที่ยังไม่ได้ตรวจสอบบนอุปกรณ์จริงใน v0.1.6: **ตัวอย่างทดสอบการแจ้งเตือน** (`AlertMode.previewLine`·`testOutcome` การแสดงผล), การวาดใหม่เมื่อกลับจากแอปอื่น (`needsResumeRender`) และการอัปเดตทันทีเมื่อสลับการแจ้งเตือน, เส้นทาง `UpdateProvider.openFile` `O_NOFOLLOW`·`S_ISREG` บน Android จริง (ทดสอบสัญญาซอร์สโค้ดเท่านั้น), `rel` หลายโทเคนใน HTML รุ่นจริงของ GitHub สิ่งที่ยังไม่ได้ตรวจสอบบนอุปกรณ์จริงใน v0.1.5: **บรรทัดสำรอง JSON ล่าสุด** (`BackupStamp` — การแสดงผลคำบรรยายบนการ์ดและความสำเร็จ/ล้มเหลวของคลิปบอร์ดจริง), การปฏิเสธ `cache/updates` ที่เป็น symlink บนอุปกรณ์ Android จริง, ขอบเขตแอตทริบิวต์ของ HTML รุ่น GitHub จริง (`attrStep`) สิ่งที่ยังไม่ได้ตรวจสอบบนอุปกรณ์จริงใน v0.1.4: **ไฮไลต์สถานะคัดลอก URL ของทางลัด** (`CopyNote` — การแสดงผลจริงของปุ่ม `✓ 복사됨` บรรทัดสถานะ คอลเอาต์การ์ดตรวจสอบ และการเขียนคลิปบอร์ด) การที่เซิร์ฟเวอร์ปล่อยสล็อตหลัง 150 ms แม้มีไคลเอนต์หยดไบต์บน Wi-Fi จริง และการเก็บกวาดซ็อกเก็ตที่ถูกปฏิเสธ 503 การเปิดด้วย `LinkOption.NOFOLLOW_LINKS` บน Android และขอบเขตเครื่องหมายคำพูดใน HTML หน้าปล่อย GitHub จริง ข้อจำกัดจากรุ่นก่อนหน้า: การแสดงผลจริงของ**บรรทัดปรับเวลาระหว่างนั่ง** (`CountdownNote`) และแถบความคืบหน้าที่ปรับแล้ว (ข้อความและการคำนวณเป็นเพียงการทดสอบ JVM และสัญญาซอร์สโค้ด), การ**ปฏิเสธsymlink** บนอุปกรณ์และระบบไฟล์จริง (`isIntactApk` · `cleanupStaleApks` · `storeVerifiedApk` · `UpdateProvider` — ทดสอบไฟล์ระบบ JVM ในเครื่องเท่านั้น; `UpdateProvider` ของ Android ตรวจเฉพาะสัญญาซอร์สโค้ด), ความรู้สึกของ **slowloris และการปฏิเสธ 503 เมื่อเชื่อมต่อเกิน** บน Wi-Fi จริง (ทดสอบซ็อกเก็ตในเครื่องเท่านั้น), การติดตั้งและเรียกใช้บน OPPO Pad Mini (OPD2515) หรืออุปกรณ์อื่น และเลย์เอาต์จริงของการ์ดนับถอยหลัง (งบ 360dp และข้อความเป็นเพียงการทดสอบ JVM), การปฏิเสธ Host/Origin 403 จาก iPhone Shortcuts จริงหรือหน้าเว็บอื่น, หน้าจอเลือกไฟล์ SAF, HTML รุ่น GitHub จริง, การหยุดสื่อ/ช่องแจ้งเตือนเงียบ/รูปแบบการสั่นในแอปวิดีโอจริง และ API เวลาถึงแบบเรียลไทม์ของพอร์ทัลข้อมูลสาธารณะ (มีเพียงฮุกเก็บคีย์)

## สัญญาอนุญาต

GPL-3.0-only ดู `LICENSE` และ `THIRD_PARTY_NOTICES.md`
