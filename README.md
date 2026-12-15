# Bolt บาท/กม.

แอป Android แสดง popup เล็กๆ "฿X.XX / กม." ตอนมีงานเข้าในแอป Bolt Driver
สูตร: รายได้สุทธิ ÷ (ระยะไปรับ + ระยะไปส่ง)  เช่น 39.55 ÷ (2.9 + 2.5) = 7.32 บ./กม.

## วิธี build เป็น APK (เลือกอย่างใดอย่างหนึ่ง)

### A) Android Studio (ง่ายสุด)
1. ติดตั้ง Android Studio แล้ว File > Open เลือกโฟลเดอร์นี้
2. รอ Gradle sync เสร็จ
3. Build > Build Bundle(s) / APK(s) > Build APK(s)
4. ไฟล์อยู่ที่ app/build/outputs/apk/debug/app-debug.apk

### B) GitHub Actions (ไม่ต้องลงอะไรในเครื่อง)
1. สร้าง repo ใหม่บน GitHub แล้วอัปโหลดไฟล์ทั้งหมดในโฟลเดอร์นี้ (รวม .github)
2. แท็บ Actions > Build APK > Run workflow
3. ดาวน์โหลดไฟล์ APK จาก Artifacts (BoltPerKm-apk)

## ติดตั้งบนมือถือ
1. ส่งไฟล์ APK เข้ามือถือ กดติดตั้ง (อนุญาต "ติดตั้งแอปจากแหล่งที่ไม่รู้จัก")
2. เปิดแอป "Bolt บาท/กม." > กดปุ่ม 1 > เปิดใช้บริการ "Bolt บาท/กม." ใน การช่วยเหลือพิเศษ
   - Android 13+ ถ้าสวิตช์กดไม่ได้: ตั้งค่า > แอป > Bolt บาท/กม. > ⋮ > อนุญาตการตั้งค่าที่ถูกจำกัด
3. กด "ทดสอบ popup" เพื่อดูตำแหน่ง/สี

## ปรับแต่ง
- สีเขียว/เหลือง/แดง ตามเกณฑ์ บาท/กม. ที่ตั้งในแอป (ค่าเริ่มต้น 7 / 5)
- popup ไม่รับการสัมผัส จึงไม่บังปุ่ม "รับงาน"

## ถ้า popup ไม่ขึ้น
Bolt อาจเปลี่ยนหน้าตา/ข้อความของการ์ดงาน แก้ regex ใน `FareParser.kt`
(package ของ Bolt Driver คือ `ee.mtakso.driver` อยู่ใน `FareAccessibilityService.kt`)
