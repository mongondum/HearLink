# Safety / ข้อจำกัด

**Engineering prototype ONLY. Do not use as a medical hearing aid.**

- Start with the headset off the head, system media volume at minimum, and the
  app signal setting at 0. Use a bench setup, not a person, to characterize output.
- Digital peak limiting and attenuation do not establish acoustic SPL, bone-conduction
  force level, exposure safety, or compatibility with hearing loss. The headset may
  have its own gain, processing and mechanical coupling. A calibrated measurement
  setup and qualified hearing-care/engineering review are necessary.
- A2DP is designed for media; end-to-end latency may be too high for conversation.
  The phone can reroute audio before the app detects it and playback buffers may
  retain sound even after a stop. No complete mute or route isolation is promised.
- No automatic restart; output begins at zero for each session. Do not rely on
  emergency stop alone; remove headset and disconnect equipment if needed.
- Stop and investigate unexpected noise, routing changes, interruptions or overheating.
- No diagnosis, treatment, hearing protection or medical-device efficacy is claimed.
  Hearing impairment may require professional audiologic evaluation.
- Before public distribution: independent safety review, acoustic/force output
  characterization, privacy and security review, accessibility validation and
  applicable regulatory assessment. Charity or free distribution does not remove
  the need to assess legal and clinical obligations.

## ภาษาไทย
ต้นแบบทางวิศวกรรมเท่านั้น ยังไม่ใช่เครื่องช่วยฟังทางการแพทย์
ทดสอบโดยถอดหูฟังออกจากศีรษะ ลดเสียง Media และใช้เครื่องวัดที่เหมาะสม
ก่อนนำไปทดสอบในคน ต้องให้ผู้เชี่ยวชาญด้านการได้ยินกับวิศวกรประเมินความปลอดภัย
เพดาน PCM ไม่ใช่เพดานความดังจริงหรือแรงสั่นที่กระดูก หูฟังอาจมี gain ของตัวเอง
เมื่อ Bluetooth หลุด Android อาจส่งเสียงผิดอุปกรณ์ชั่วคราวหรือยังมีเสียงค้างใน buffer
การกดหยุดไม่สามารถรับประกันการตัดเสียงจริงทันทีทุกสถานการณ์
