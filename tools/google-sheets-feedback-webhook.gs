/**
 * GAC Cockpit Launcher — Google Sheets Feedback & Bug Report Webhook
 *
 * วิธีตั้งค่า (ทำครั้งเดียว ~1 นาที):
 * 1. สร้าง Google Sheet ใหม่ (เช่น "GAC Cockpit Feedback & Bugs")
 * 2. กดเมนู Extensions (ส่วนขยาย) → Apps Script
 * 3. ลบโค้ดเดิมทั้งหมด แล้ววางโค้ดไฟล์นี้ลงไป → กด Save
 * 4. (ไม่บังคับ) กรอกอีเมลของคุณใน NOTIFY_EMAIL หากต้องการรับแจ้งเตือนทันที
 * 5. กด Deploy → New deployment → เลือกประเภท "Web app"
 *    - Execute as: Me
 *    - Who has access: Anyone
 * 6. คัดลอก URL ที่ลงท้ายด้วย /exec ไปวางในช่อง "webhookUrl" ของไฟล์ feedback-config.json
 *    แล้ว Push ขึ้น GitHub — ทั้งแอป Android และหน้าเว็บจะส่งข้อมูลเข้าชีตนี้ทันทีโดยไม่ต้อง Rebuild APK!
 */

var SHEET_NAME = "Feedback & Bugs";
var NOTIFY_EMAIL = ""; // เช่น "yourname@gmail.com" (ปล่อยว่างไว้ได้ถ้าไม่ต้องการอีเมลแจ้งเตือน)

var HEADERS = [
  "วัน-เวลา (ไทย)",
  "ช่องทาง",
  "ประเภท",
  "คะแนน",
  "รุ่นรถ",
  "เวอร์ชันแอป",
  "อุปกรณ์ / AI Box",
  "ข้อความจากผู้ใช้",
  "ติดต่อกลับ",
  "ข้อมูลวินิจฉัย (Sanitized)",
  "Crash StackTrace"
];

function safeCell(val) {
  var s = val === undefined || val === null ? "" : String(val);
  // Prevent Google Sheets formula injection from untrusted user input
  if (/^[=+\-@\t\r]/.test(s)) {
    return "'" + s;
  }
  return s.slice(0, 40000);
}

function getOrCreateSheet() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName(SHEET_NAME);
  if (!sheet) {
    sheet = ss.insertSheet(SHEET_NAME);
    sheet.getRange(1, 1, 1, HEADERS.length).setValues([HEADERS]);
    sheet.getRange(1, 1, 1, HEADERS.length)
      .setFontWeight("bold")
      .setBackground("#111827")
      .setFontColor("#F9FAFB")
      .setVerticalAlignment("middle");
    sheet.setFrozenRows(1);
    sheet.setColumnWidths(1, 1, 155);
    sheet.setColumnWidths(2, 1, 100);
    sheet.setColumnWidths(3, 1, 100);
    sheet.setColumnWidths(4, 1, 70);
    sheet.setColumnWidths(5, 1, 140);
    sheet.setColumnWidths(6, 1, 115);
    sheet.setColumnWidths(7, 1, 200);
    sheet.setColumnWidths(8, 1, 320);
    sheet.setColumnWidths(9, 1, 160);
    sheet.setColumnWidths(10, 1, 320);
    sheet.setColumnWidths(11, 1, 360);
  }
  return sheet;
}

function doGet() {
  return ContentService
    .createTextOutput(JSON.stringify({
      ok: true,
      service: "GAC Cockpit Feedback Webhook",
      sheet: SHEET_NAME
    }))
    .setMimeType(ContentService.MimeType.JSON);
}

function doPost(e) {
  try {
    var raw = (e && e.postData && e.postData.contents) ? e.postData.contents : "{}";
    var data = JSON.parse(raw);

    var nowThai = Utilities.formatDate(new Date(), "Asia/Bangkok", "yyyy-MM-dd HH:mm:ss");
    var category = String(data.category || "feedback").toLowerCase();
    var ratingVal = data.rating ? (String(data.rating) + "/5") : "-";

    var row = [
      nowThai,
      safeCell(data.source || "unknown"),
      safeCell(category),
      safeCell(ratingVal),
      safeCell(data.carModel || "-"),
      safeCell(data.appVersion || "-"),
      safeCell(data.deviceInfo || "-"),
      safeCell(data.message || ""),
      safeCell(data.contact || ""),
      safeCell(data.diagnostics || ""),
      safeCell(data.crashTrace || "")
    ];

    var sheet = getOrCreateSheet();
    sheet.appendRow(row);
    var lastRow = sheet.getLastRow();

    // Highlight bug and crash reports softly so urgent issues stand out
    if (category === "bug" || category === "crash") {
      sheet.getRange(lastRow, 1, 1, HEADERS.length).setBackground("#FCE8E6");
    } else if (category === "feature") {
      sheet.getRange(lastRow, 1, 1, HEADERS.length).setBackground("#EEF6FF");
    }

    if (NOTIFY_EMAIL && NOTIFY_EMAIL.indexOf("@") > 0) {
      var subject = "[GAC Cockpit " + category.toUpperCase() + "] " + (data.appVersion || "") + " - " + (data.carModel || "");
      var body =
        "เวลา: " + nowThai + "\n" +
        "ช่องทาง: " + (data.source || "-") + "\n" +
        "ประเภท: " + category + " | คะแนน: " + ratingVal + "\n" +
        "รุ่นรถ: " + (data.carModel || "-") + "\n" +
        "อุปกรณ์: " + (data.deviceInfo || "-") + "\n" +
        "ติดต่อกลับ: " + (data.contact || "-") + "\n\n" +
        "ข้อความ:\n" + (data.message || "-") + "\n\n" +
        "ข้อมูลวินิจฉัย:\n" + (data.diagnostics || "-") +
        (data.crashTrace ? ("\n\nCrash StackTrace:\n" + data.crashTrace) : "");
      MailApp.sendEmail(NOTIFY_EMAIL, subject, body);
    }

    return ContentService
      .createTextOutput(JSON.stringify({ ok: true, row: lastRow }))
      .setMimeType(ContentService.MimeType.JSON);
  } catch (err) {
    return ContentService
      .createTextOutput(JSON.stringify({ ok: false, error: String(err) }))
      .setMimeType(ContentService.MimeType.JSON);
  }
}
