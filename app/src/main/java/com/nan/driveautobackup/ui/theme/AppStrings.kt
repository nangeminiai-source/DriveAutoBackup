package com.nan.driveautobackup.ui.theme

/**
 * Centralized strings for bilingual support (Indonesia/English)
 * All user-facing texts should come from here
 * 
 * Usage: AppStrings.getString("login_title") or AppStrings.loginTitle
 */
object AppStrings {
    
    // Current language code: "id" or "en"
    var language: String = "id"
    
    // ============ LOGIN SCREEN ============
    val loginSubtitle: String
        get() = if (language == "en") 
            "Connect Google Drive to start backing up your files."
        else 
            "Hubungkan Google Drive untuk mulai mencadangkan file Anda."
    
    val loginButton: String
        get() = if (language == "en") "Sign in with Google" else "Masuk dengan Google"
    
    // ============ DASHBOARD ============
    val dashboardHeader: String
        get() = "DriveAutoBackup"
    
    val dashboardSubheader: String
        get() = if (language == "en") "Free up your phone storage" else "Bebaskan storage HP-mu"
    
    val googleDriveConnected: String
        get() = if (language == "en") "Google Drive Connected" else "Google Drive Terhubung"
    
    val storageDrive: String
        get() = "Storage Drive"
    
    val available: String
        get() = if (language == "en") "available" else "tersedia"
    
    val filesBackedUp: String
        get() = if (language == "en") "Files backed up" else "File di-backup"
    
    val storageSaved: String
        get() = if (language == "en") "Verified size" else "Ukuran terverifikasi"
    
    val backupNow: String
        get() = if (language == "en") "Backup Now" else "Backup Sekarang"
    
    val processingBackup: String
        get() = if (language == "en") "Processing Backup..." else "Memproses Backup..."
    
    val lastBackupSuccess: String
        get() = if (language == "en") "Last verified" else "Verifikasi terakhir"
    
    val lastChecked: String
        get() = if (language == "en") "Last checked" else "Terakhir dicek"
    
    val nextBackup: String
        get() = if (language == "en") "Estimated next run" else "Estimasi berikutnya"
    
    val activeFolders: String
        get() = if (language == "en") "Active Folders" else "Folder Aktif"
    
    val viewAll: String
        get() = if (language == "en") "View All" else "Lihat Semua"
    
    val recentActivity: String
        get() = if (language == "en") "Recent Activity" else "Aktivitas Terakhir"
    
    // ============ TIME FORMATTING ============
    val today: String
        get() = if (language == "en") "Today" else "Hari ini"
    
    val yesterday: String
        get() = if (language == "en") "Yesterday" else "Kemarin"
    
    val justNow: String
        get() = if (language == "en") "Just now" else "Baru saja"
    
    fun minutesAgo(minutes: Long): String =
        if (language == "en") "$minutes minutes ago" else "$minutes menit lalu"
    
    fun hoursAgo(hours: Long): String =
        if (language == "en") "$hours hours ago" else "$hours jam lalu"
    
    fun daysAgo(days: Long): String =
        if (language == "en") "$days days ago" else "$days hari lalu"
    
    fun hoursLater(hours: Long): String =
        if (language == "en") "$hours hours later" else "$hours jam lagi"
    
    fun minutesLater(minutes: Long): String =
        if (language == "en") "$minutes minutes later" else "$minutes menit lagi"
    
    val soon: String
        get() = if (language == "en") "Soon" else "Segera"
    
    val uploading: String
        get() = if (language == "en") "Uploading..." else "Sedang upload..."
    
    // ============ ACCOUNT SCREEN ============
    val successRate: String
        get() = if (language == "en") "Success (last 50)" else "Sukses (50 terakhir)"
    
    val totalBackupFiles: String
        get() = if (language == "en") "Verified files" else "File terverifikasi"
    
    val storageSavedLabel: String
        get() = if (language == "en") "Verified size" else "Ukuran terverifikasi"
    
    val daysActive: String
        get() = if (language == "en") "Active days (last 50)" else "Hari aktif (50 terakhir)"
    
    val backupStats: String
        get() = if (language == "en") "Backup Statistics" else "Statistik Backup"
    
    val googleDriveStorage: String
        get() = if (language == "en") "Google Drive Storage" else "Penyimpanan Google Drive"
    
    val manage: String
        get() = if (language == "en") "Manage" else "Kelola"
    
    val used: String
        get() = if (language == "en") "used" else "terpakai"
    
    val logoutTitle: String
        get() = if (language == "en") "Log Out" else "Keluar dari Akun"
    
    // ============ SETTINGS SCREEN ============
    val settingsTitle: String
        get() = if (language == "en") "Settings" else "Pengaturan"
    
    val settingsSubtitle: String
        get() = if (language == "en") "Configure backup rules as needed" else "Atur rules backup sesuai kebutuhan"
    
    val backupConditions: String
        get() = if (language == "en") "BACKUP CONDITIONS" else "KONDISI BACKUP"
    
    val wifiOnly: String
        get() = if (language == "en") "WiFi only" else "Hanya saat WiFi"
    
    val wifiOnlyDesc: String
        get() = if (language == "en") "Backup only runs when connected to WiFi" else "Backup hanya berjalan saat terhubung ke WiFi"
    
    val chargingOnly: String
        get() = if (language == "en") "Charging only" else "Hanya saat mengisi daya"
    
    val chargingOnlyDesc: String
        get() = if (language == "en") "Backup only runs when phone is charging" else "Backup hanya berjalan saat HP di-charge"
    
    val backupRules: String
        get() = if (language == "en") "BACKUP RULES" else "RULES BACKUP"
    
    val fileTypeFilter: String
        get() = if (language == "en") "File Type Filter" else "Filter Tipe File"
    
    val fileTypeFilterDesc: String
        get() = if (language == "en") "Choose which file types to backup" else "Pilih tipe file yang di-backup"
    
    val minSize: String
        get() = if (language == "en") "Minimum Size" else "Ukuran Minimum"
    

    val backupSchedule: String
        get() = if (language == "en") "Backup Schedule" else "Jadwal Backup"
    
    val backupScheduleDesc: String
        get() = if (language == "en") "How often backup runs" else "Seberapa sering backup berjalan"
    
    val deleteSettings: String
        get() = if (language == "en") "DELETE SETTINGS" else "PENGATURAN HAPUS"
    
    val autoDelete: String
        get() = if (language == "en") "Auto Delete" else "Auto Delete"
    
    val autoDeleteDesc: String
        get() = if (language == "en") "Delete local files after successful upload" else "Hapus file lokal setelah upload sukses"
    
    val autoDeleteWarning: String
        get() = if (language == "en") 
            "Custom folders have separate rules. Only local Android storage files with matching size, SHA-256 and MD5 can be deleted. Keep another copy of important files."
        else 
            "Folder khusus punya aturan terpisah. Hanya file penyimpanan lokal Android dengan ukuran, SHA-256 dan MD5 yang cocok yang dapat dihapus. Simpan salinan tambahan untuk file penting."
    
    val others: String
        get() = if (language == "en") "OTHERS" else "LAINNYA"
    
    val safetyCheck: String
        get() = "Safety Check"  // Keep English term
    
    val safetyCheckDesc: String
        get() = if (language == "en") "Verify files before deleting" else "Verifikasi file sebelum menghapus"
    
    val active: String
        get() = if (language == "en") "Active" else "Aktif"
    
    val inactive: String
        get() = if (language == "en") "Inactive" else "Tidak Aktif"
    
    val languageLabel: String
        get() = if (language == "en") "Language" else "Bahasa"
    
    val languageDesc: String
        get() = if (language == "en") "Choose app language" else "Pilih bahasa aplikasi"
    
    val dialogLanguageTitle: String
        get() = if (language == "en") "Select Language" else "Pilih Bahasa"
    
    val dialogRestartInfo: String
        get() = if (language == "en") 
            "App will restart to apply the language change"
        else 
            "Aplikasi akan dimulai ulang untuk menerapkan perubahan bahasa"
    
    // ============ THEME SETTINGS ============
    val themeLabel: String
        get() = if (language == "en") "Theme" else "Tema"
    
    val themeDesc: String
        get() = if (language == "en") "Choose app appearance" else "Pilih tampilan aplikasi"
    
    val dialogThemeTitle: String
        get() = if (language == "en") "Select Theme" else "Pilih Tema"
    
    val themeLight: String
        get() = if (language == "en") "Light" else "Terang"
    
    val themeDark: String
        get() = if (language == "en") "Dark" else "Gelap"
    
    val themeSystem: String
        get() = if (language == "en") "Follow System" else "Ikuti Sistem"
    
    // ============ HISTORY SCREEN ============
    val historyTitle: String
        get() = if (language == "en") "History" else "Riwayat"
    
    val historySubtitle: String
        get() = if (language == "en") "Page totals · up to 2,000 events" else "Total halaman ini · maks. 2.000 aktivitas"
    
    val all: String
        get() = if (language == "en") "All" else "Semua"
    
    val success: String
        get() = if (language == "en") "Success" else "Berhasil"
    
    val inProgress: String
        get() = if (language == "en") "In Progress" else "Proses"
    
    val failed: String
        get() = if (language == "en") "Failed" else "Gagal"
    
    val noHistory: String
        get() = if (language == "en") "No backup history yet" else "Belum ada riwayat backup"
    
    val noHistoryDesc: String
        get() = if (language == "en") "Your backup activities will appear here" else "Aktivitas backup akan muncul di sini"
    
    // ============ FOLDERS SCREEN ============
    val foldersTitle: String
        get() = if (language == "en") "Folders" else "Folder"
    
    val foldersSubtitle: String
        get() = if (language == "en") "Manage folders to backup" else "Kelola folder yang di-backup"
    
    val addFolder: String
        get() = if (language == "en") "Add Folder" else "Tambah Folder"
    
    val noFolders: String
        get() = if (language == "en") "No folders added yet" else "Belum ada folder ditambahkan"
    
    val noFoldersDesc: String
        get() = if (language == "en") "Tap button above to add a folder" else "Ketuk tombol di atas untuk menambah folder"
    
    // Additional strings
    val activeFoldersLabel: String
        get() = if (language == "en") "Active folders" else "Folder aktif"
    
    val totalFile: String
        get() = if (language == "en") "Total files" else "Total file"
    
    val successLower: String
        get() = if (language == "en") "success" else "berhasil"
    
    val failedLower: String
        get() = if (language == "en") "failed" else "gagal"
    
    val files: String
        get() = if (language == "en") "files" else "file"
    
    // ============ ACCOUNT SCREEN ============
    val accountTitle: String
        get() = if (language == "en") "Account" else "Akun"
    
    val accountSubtitle: String
        get() = if (language == "en") "Manage Google Drive account" else "Kelola akun Google Drive"
    
    val connected: String
        get() = if (language == "en") "Connected" else "Terhubung"
    
    val usedStorage: String
        get() = if (language == "en") "Used" else "Terpakai"
    
    val fromStorage: String
        get() = if (language == "en") "of" else "dari"
    
    val other: String
        get() = if (language == "en") "Other" else "Lainnya"
    
    val securityPrivacy: String
        get() = if (language == "en") "Security & Privacy" else "Keamanan & Privasi"
    
    val securityPrivacyDesc: String
        get() = if (language == "en") "Manage access and permissions" else "Kelola akses dan izin"
    
    val notifications: String
        get() = if (language == "en") "Notifications" else "Notifikasi"
    
    val notificationsDesc: String
        get() = if (language == "en") "Set notification preferences" else "Atur preferensi notifikasi"
    
    val helpSupport: String
        get() = if (language == "en") "Help & Support" else "Bantuan & Dukungan"
    
    val helpSupportDesc: String
        get() = if (language == "en") "FAQ and contact us" else "FAQ dan hubungi kami"
    
    val aboutApp: String
        get() = if (language == "en") "About App" else "Tentang Aplikasi"
    
    val rateApp: String
        get() = if (language == "en") "Rate App" else "Beri Rating"
    
    val rateAppDesc: String
        get() = if (language == "en") "Help us with a review" else "Bantu kami dengan review"
    
    val logoutButton: String
        get() = if (language == "en") "Log Out" else "Keluar dari Akun"
    
    val logoutDialogTitle: String
        get() = if (language == "en") "Log Out?" else "Keluar dari Akun?"
    
    val logoutDialogMessage: String
        get() = if (language == "en") 
            "You will be logged out of Google Drive. Folder choices, activity and settings will be cleared. Drive files are kept."
        else 
            "Kamu akan keluar dari akun Google Drive. Daftar folder, riwayat dan pengaturan lokal akan dibersihkan. File Drive tetap ada."
    
    val logout: String
        get() = if (language == "en") "Log Out" else "Keluar"
    
    val cancel: String
        get() = if (language == "en") "Cancel" else "Batal"
    
    // ============ COMMON DIALOG BUTTONS ============
    val done: String
        get() = if (language == "en") "Done" else "Selesai"
    
    val close: String
        get() = if (language == "en") "Close" else "Tutup"
    
    val back: String
        get() = if (language == "en") "Back" else "Kembali"
    
    // ============ MIN SIZE DIALOG ============
    val minSizeTitle: String
        get() = if (language == "en") "Minimum Size" else "Ukuran Minimum"
    
    val minSizeDesc: String
        get() = if (language == "en") 
            "Files below this size will not be backed up"
        else 
            "File di bawah ukuran ini tidak akan di-backup"
    
    val noLimit: String
        get() = if (language == "en") "No limit" else "Tanpa batas"
    
    // ============ FILE SIZE FILTER DIALOG (NEW) ============
    val fileSizeFilterTitle: String
        get() = if (language == "en") "File Size Filter" else "Filter Ukuran File"
    
    val fileSizeFilterDesc: String
        get() = if (language == "en") 
            "Choose the file size range to backup"
        else 
            "Pilih rentang ukuran file yang di-backup"
    
    val fileSizeMinMaxError: String
        get() = if (language == "en")
            "Minimum size must be less than maximum size"
        else
            "Ukuran minimum harus lebih kecil dari ukuran maksimum"
    
    val fileSizeFilterSetting: String
        get() = if (language == "en") "File Size Filter" else "Filter Ukuran"
    
    val fileSizeFilterSettingDesc: String
        get() = if (language == "en") 
            "Filter files by size"
        else 
            "Filter file berdasarkan ukuran"
    
    val allSizes: String
        get() = if (language == "en") "All sizes" else "Semua ukuran"
    
    val smallFilesOnly: String
        get() = if (language == "en") "Small (< 10 MB)" else "Kecil (< 10 MB)"
    
    val photosAndDocs: String
        get() = if (language == "en") "Medium (< 25 MB)" else "Sedang (< 25 MB)"
    
    val noLargeVideos: String
        get() = if (language == "en") "Large (< 100 MB)" else "Besar (< 100 MB)"
    
    val custom: String
        get() = "Custom"
    
    val minLabel: String
        get() = "Min"
    
    val maxLabel: String
        get() = "Max"
    
    val daysUnit: String
        get() = if (language == "en") "days" else "hari"
    
    // ============ BACKUP SCHEDULE DIALOG ============
    val backupScheduleTitle: String
        get() = if (language == "en") "Backup Schedule" else "Jadwal Backup"
    
    val backupScheduleDialogDesc: String
        get() = if (language == "en") 
            "Choose how often backup runs automatically"
        else 
            "Pilih seberapa sering backup berjalan otomatis"
    
    fun every15Minutes(): String = if (language == "en") "Every 15 minutes" else "Setiap 15 menit"
    fun every30Minutes(): String = if (language == "en") "Every 30 minutes" else "Setiap 30 menit"
    fun every1Hour(): String = if (language == "en") "Every 1 hour" else "Setiap 1 jam"
    fun every3Hours(): String = if (language == "en") "Every 3 hours" else "Setiap 3 jam"
    fun every6Hours(): String = if (language == "en") "Every 6 hours" else "Setiap 6 jam"
    fun every12Hours(): String = if (language == "en") "Every 12 hours" else "Setiap 12 jam"
    fun every24Hours(): String = if (language == "en") "Every 24 hours" else "Setiap 24 jam"
    
    // ============ FILE TYPE FILTER DIALOG ============
    val fileTypeFilterTitle: String
        get() = if (language == "en") "File Type Filter" else "Filter Tipe File"
    
    val fileTypeFilterDialogDesc: String
        get() = if (language == "en") 
            "Choose which file types to backup"
        else 
            "Pilih tipe file yang ingin di-backup"
    
    val images: String
        get() = if (language == "en") "Images" else "Gambar"
    
    val videos: String
        get() = if (language == "en") "Videos" else "Video"
    
    val documents: String
        get() = if (language == "en") "Documents" else "Dokumen"
    
    val audio: String
        get() = if (language == "en") "Audio" else "Audio"
    
    val othersFiles: String
        get() = if (language == "en") "Others" else "Lainnya"
    
    val othersFilesDesc: String
        get() = if (language == "en") "zip, apk, and other files" else "zip, apk, dan file lainnya"
    
    // ============ AUTO DELETE DIALOG ============
    val autoDeleteDialogDesc: String
        get() = if (language == "en") 
            "Delete local files after successful backup"
        else 
            "Hapus file lokal setelah backup sukses"
    
    val never: String
        get() = if (language == "en") "Never" else "Jangan pernah"
    
    val deleteImmediately: String
        get() = if (language == "en") "Delete immediately" else "Langsung hapus"
    
    val after1Day: String
        get() = if (language == "en") "After 1 day" else "Setelah 1 hari"
    
    val after7Days: String
        get() = if (language == "en") "After 7 days" else "Setelah 7 hari"
    
    val after30Days: String
        get() = if (language == "en") "After 30 days" else "Setelah 30 hari"
    
    val autoDeleteApplyPrevious: String
        get() = if (language == "en")
            "Also apply to previously uploaded files"
        else
            "Terapkan juga ke file yang sudah di-upload sebelumnya"
    
    val autoDeleteApplyPreviousWarning: String
        get() = if (language == "en")
            "Old files that have passed the time limit will be deleted on the next backup"
        else
            "File lama yang sudah melewati batas waktu akan diperiksa lagi di backup berikutnya"
    
    val autoDeleteApplyPreviousConfirmTitle: String
        get() = if (language == "en") "Warning" else "Peringatan"
    
    val autoDeleteApplyPreviousConfirmMessage: String
        get() = if (language == "en")
            "Old files that have passed the time limit will be automatically deleted on the next backup.\n\nMake sure your important files are safe in Google Drive."
        else
            "File lama yang sudah melewati batas waktu akan otomatis terhapus di backup berikutnya.\n\nPastikan file penting sudah aman di Google Drive."
    
    val autoDeleteApplyPreviousConfirmButton: String
        get() = if (language == "en") "Apply" else "Terapkan"
    
    val autoDeleteNewOnlyInfo: String
        get() = if (language == "en")
            "Auto Delete only applies to files uploaded after this feature is activated"
        else
            "Auto Delete hanya berlaku untuk file yang di-upload setelah fitur ini diaktifkan"
    
    // ============ SAFETY CHECK DIALOG ============
    val safetyCheckDialogDesc: String
        get() = if (language == "en") 
            "Verify files before deleting"
        else 
            "Verifikasi file sebelum menghapus"
    
    val safetyCheckInactive: String
        get() = if (language == "en") "Inactive" else "Tidak Aktif"
    
    val safetyCheckInactiveDesc: String
        get() = if (language == "en") 
            "Local files are deleted after successful upload without additional verification"
        else 
            "File lokal dihapus setelah upload berhasil tanpa verifikasi tambahan"
    
    val safetyCheckActive: String
        get() = if (language == "en") "Active (Recommended)" else "Aktif (Direkomendasikan)"
    
    val safetyCheckActiveDesc: String
        get() = if (language == "en") 
            "Verify file size and MD5 checksum before deleting local files"
        else 
            "Verifikasi ukuran file dan MD5 checksum sebelum menghapus file lokal"
    
    // ============ RATE APP DIALOG ============
    val rateAppTitle: String
        get() = if (language == "en") "Rate App" else "Beri Rating"
    
    val rateAppQuestion: String
        get() = if (language == "en") "How was your experience?" else "Bagaimana pengalaman Anda?"
    
    val submitRating: String
        get() = if (language == "en") "Submit Rating" else "Kirim Rating"
    
    val maybeLater: String
        get() = if (language == "en") "Maybe Later" else "Nanti Saja"
    
    val thankYouRating: String
        get() = if (language == "en") "Thank you for your rating!" else "Terima kasih atas rating Anda!"
    
    // ============ ABOUT APP DIALOG ============
    val aboutAppDesc: String
        get() = if (language == "en") 
            "Automatic backup app to Google Drive that is secure, fast, and battery efficient."
        else 
            "Aplikasi backup otomatis ke Google Drive yang aman, cepat, dan hemat baterai."
    
    val developer: String
        get() = "Developer"
    
    // ============ HELP FAQ DIALOG ============
    val helpFaqTitle: String
        get() = if (language == "en") "Help & FAQ" else "Bantuan & FAQ"
    
    val faqSubtitle: String
        get() = if (language == "en") "Frequently asked questions" else "Pertanyaan yang sering diajukan"
    
    // FAQ Questions and Answers
    val faqQ1: String
        get() = if (language == "en") 
            "How to choose folders for backup?"
        else 
            "Bagaimana cara memilih folder untuk di-backup?"
    
    val faqA1: String
        get() = if (language == "en") 
            "Open the 'Folders' tab, tap the '+ Add Folder' button, then select the folder you want to backup from your device storage."
        else 
            "Buka tab 'Folders', ketuk tombol '+ Tambah Folder', lalu pilih folder yang ingin di-backup dari penyimpanan perangkat Anda."
    
    val faqQ2: String
        get() = if (language == "en") 
            "Does backup run automatically?"
        else 
            "Apakah backup berjalan otomatis?"
    
    val faqA2: String
        get() = if (language == "en") 
            "Yes! After you enable a folder for backup, the app will automatically backup new files according to the schedule you set in Settings > Backup Schedule."
        else 
            "Ya! Setelah Anda mengaktifkan folder untuk backup, aplikasi akan secara otomatis mem-backup file baru sesuai jadwal yang Anda tentukan di Pengaturan > Jadwal Backup."
    
    val faqQ3: String
        get() = if (language == "en") 
            "How does Auto Delete work?"
        else 
            "Bagaimana cara kerja Auto Delete?"
    
    val faqA3: String
        get() = if (language == "en") 
            "If enabled, local files will be automatically deleted after successful upload to Google Drive. Deletion occurs at least 1 day after upload is complete, according to the duration you set.\n\nBefore deletion, the system verifies file size and data integrity (MD5) to ensure the file is safely stored in Google Drive. If verification fails, the local file will not be deleted."
        else 
            "Jika diaktifkan, file lokal akan otomatis dihapus setelah berhasil di-upload ke Google Drive. Penghapusan dilakukan minimal 1 hari setelah upload selesai, sesuai durasi yang Anda atur.\n\nSebelum penghapusan, sistem memverifikasi ukuran dan integritas data (MD5) untuk memastikan file tersimpan dengan aman di Google Drive. Jika verifikasi gagal, file lokal tidak akan dihapus."
    
    val faqQ5: String
        get() = if (language == "en") 
            "Will deleted files from Google Drive be re-uploaded?"
        else 
            "Apakah file yang dihapus dari Google Drive akan di-upload ulang?"
    
    val faqA5: String
        get() = if (language == "en") 
            "Yes! The app will detect if a file is not in Google Drive and will re-upload it in the next backup."
        else 
            "Ya, jika sumber lokal masih ada dan lolos filter. File yang baru diunggah memiliki masa tunggu lima menit. Menghapus file di HP tidak menghapus salinan Drive."
    
    val faqQ6: String
        get() = if (language == "en") 
            "Why is backup not running?"
        else 
            "Mengapa backup tidak berjalan?"
    
    val faqA6: String
        get() = if (language == "en") 
            "Check settings:\n• Make sure the folder is enabled (toggle ON)\n• If 'WiFi only' is on, make sure you're connected to WiFi\n• If 'Charging only' is on, make sure the phone is charging\n• Check the file type filter, your files may not be included\n• Make sure storage permission is granted"
        else 
            "Periksa pengaturan:\n• Pastikan folder sudah diaktifkan (toggle ON)\n• Jika 'Hanya saat WiFi' aktif, pastikan terhubung ke WiFi\n• Jika 'Hanya saat mengisi daya' aktif, pastikan HP sedang di-charge\n• Periksa filter tipe file, mungkin file Anda tidak termasuk\n• Pastikan izin penyimpanan sudah diberikan"
    
    val faqQ7: String
        get() = if (language == "en") 
            "Where are backup files stored in Google Drive?"
        else 
            "Di mana file backup disimpan di Google Drive?"
    
    val faqA7: String
        get() = if (language == "en") 
            "All backup files are stored in the 'DriveAutoBackup' folder in your Google Drive. Each folder you choose will have a subfolder with the same name."
        else 
            "Semua file backup disimpan di folder 'DriveAutoBackup' di Google Drive Anda. Folder dengan nama sama dapat diberi akhiran untuk membedakan sumber."
    
    val faqQ8: String
        get() = if (language == "en") 
            "How much Google Drive quota is used?"
        else 
            "Berapa kuota Google Drive yang digunakan?"
    
    val faqA8: String
        get() = if (language == "en") 
            "You can see quota usage in the 'Account' tab. Free Google Drive provides 15 GB shared with Gmail and Google Photos."
        else 
            "Anda bisa melihat penggunaan kuota di tab 'Account'. Google Drive gratis menyediakan 15 GB yang dibagi dengan Gmail dan Google Photos."
    
    val faqQ9: String
        get() = if (language == "en") 
            "Is my data sent to other servers?"
        else 
            "Apakah data saya dikirim ke server lain?"
    
    val faqA9: String
        get() = if (language == "en") 
            "No! Your data is only stored on your local device and your personal Google Drive. We do not collect or store your data on any server."
        else 
            "Tidak! Data Anda hanya tersimpan di perangkat lokal dan Google Drive pribadi Anda. Kami tidak mengumpulkan atau menyimpan data Anda di server manapun."
    
    val faqQ10: String
        get() = if (language == "en") 
            "How to stop backup?"
        else 
            "Bagaimana cara menghentikan backup?"
    
    val faqA10: String
        get() = if (language == "en") 
            "There are several ways:\n• Turn off the folder toggle in the 'Folders' tab\n• Logout from your Google account in the 'Account' tab\n• Uninstall the app"
        else 
            "Ada beberapa cara:\n• Matikan toggle folder di tab 'Folders'\n• Logout dari akun Google di tab 'Account'\n• Uninstall aplikasi"
    
    val faqQ11: String
        get() = if (language == "en") 
            "Does backup drain the battery?"
        else 
            "Apakah backup menguras baterai?"
    
    val faqA11: String
        get() = if (language == "en") 
            "The app is optimized for battery efficiency. Use the 'Charging only' option if you're concerned about battery."
        else 
            "Aplikasi dioptimalkan untuk hemat baterai. Gunakan opsi 'Hanya saat mengisi daya' jika khawatir tentang baterai."
    
    val faqQ12: String
        get() = if (language == "en")
            "Why are there duplicate files in my Drive after renaming?"
        else
            "Kenapa ada file duplikat di Drive saya setelah rename?"

    val faqA12: String
        get() = if (language == "en")
            "If you rename a file on your phone, the app will treat it as a new file and upload it again. The old file with the previous name will remain in Drive and is not deleted automatically. You can delete it manually from Google Drive."
        else
            "Jika kamu mengganti nama file di HP, aplikasi akan menganggapnya sebagai file baru dan menguploadnya kembali. File lama dengan nama sebelumnya tetap tersimpan di Drive dan tidak dihapus otomatis. Kamu bisa menghapusnya secara manual dari Drive."
    
    // ============ SECURITY PRIVACY SCREEN ============
    val securityPrivacyTitle: String
        get() = if (language == "en") "Security & Privacy" else "Keamanan & Privasi"
    
    val dataYoursTitle: String
        get() = if (language == "en") "Your Data is 100% Yours" else "Data Anda 100% Milik Anda"
    
    val dataYoursDesc: String
        get() = if (language == "en") 
            "We do not collect, store, or send your data to any server. All backups go directly to your personal Google Drive."
        else 
            "Kami tidak mengumpulkan, menyimpan, atau mengirim data Anda ke server manapun. Semua backup langsung ke Google Drive pribadi Anda."
    
    val securityFeatures: String
        get() = if (language == "en") "Security Features" else "Fitur Keamanan"
    
    val oauthTitle: String
        get() = "OAuth 2.0 Authentication"
    
    val oauthDesc: String
        get() = if (language == "en") 
            "Official authentication from Google. We never see or store your password."
        else 
            "Autentikasi resmi dari Google. Kami tidak pernah melihat atau menyimpan password Anda."
    
    val encryptionTitle: String
        get() = if (language == "en") "HTTPS/TLS Encryption" else "Enkripsi HTTPS/TLS"
    
    val encryptionDesc: String
        get() = if (language == "en") 
            "All data transfers to Google Drive use industry-standard encryption."
        else 
            "Semua transfer data ke Google Drive menggunakan enkripsi standar industri."
    
    val localStorageTitle: String
        get() = if (language == "en") "Local Storage" else "Penyimpanan Lokal"
    
    val localStorageDesc: String
        get() = if (language == "en") 
            "Settings and history are only stored on your device, not on our servers."
        else 
            "Pengaturan dan riwayat hanya tersimpan di perangkat Anda, tidak di server kami."
    
    val safetyCheckTitle: String
        get() = "Safety Check"
    
    val safetyCheckSecurityDesc: String
        get() = if (language == "en") 
            "Verify file size and checksum before deleting local files."
        else 
            "Verifikasi ukuran file dan checksum sebelum menghapus file lokal."
    
    val permissionsNeeded: String
        get() = if (language == "en") "Permissions Required" else "Izin yang Dibutuhkan"
    
    val permStorage: String
        get() = if (language == "en") "Storage" else "Penyimpanan"
    val permStorageReason: String
        get() = if (language == "en") "To read files to be backed up" else "Untuk membaca file yang akan di-backup"
    
    val permInternet: String
        get() = "Internet"
    val permInternetReason: String
        get() = if (language == "en") "To upload files to Google Drive" else "Untuk meng-upload file ke Google Drive"
    
    val permNetworkStatus: String
        get() = if (language == "en") "Network Status" else "Status Jaringan"
    val permNetworkStatusReason: String
        get() = if (language == "en") "To detect WiFi connection" else "Untuk mendeteksi koneksi WiFi"
    
    val permBootCompleted: String
        get() = "Boot Completed"
    val permBootCompletedReason: String
        get() = if (language == "en") "To continue backup after restart" else "Untuk melanjutkan backup setelah restart"
    
    val permForegroundService: String
        get() = "Foreground Service"
    val permForegroundServiceReason: String
        get() = if (language == "en") "For backup to run in background" else "Untuk backup berjalan di latar belakang"
    
    val permNotificationsPerm: String
        get() = if (language == "en") "Notifications" else "Notifikasi"
    val permNotificationsReason: String
        get() = if (language == "en") "To notify backup status" else "Untuk memberitahu status backup"
    
    val fullDocuments: String
        get() = if (language == "en") "Full Documents" else "Dokumen Lengkap"
    
    val readPrivacyPolicy: String
        get() = if (language == "en") "Read Full Privacy Policy" else "Baca Kebijakan Privasi Lengkap"
    
    // ============ NOTIFICATION SETTINGS SCREEN ============
    val notificationSettingsTitle: String
        get() = if (language == "en") "Notifications" else "Notifikasi"
    
    val notificationActive: String
        get() = if (language == "en") "Active" else "Aktif"
    
    val notificationInactive: String
        get() = if (language == "en") "Inactive" else "Nonaktif"
    
    val notificationTypes: String
        get() = if (language == "en") "Notification Types" else "Jenis Notifikasi"
    
    val backupSuccessNotif: String
        get() = if (language == "en") "Backup Successful" else "Backup Berhasil"
    val backupSuccessNotifDesc: String
        get() = if (language == "en") "Notification when backup is complete" else "Notifikasi saat backup selesai"
    
    val errorNotif: String
        get() = if (language == "en") "Error / Failed" else "Error / Gagal"
    val errorNotifDesc: String
        get() = if (language == "en") "Notification when backup fails" else "Notifikasi saat backup gagal"
    
    val progressNotif: String
        get() = "Progress Backup"
    val progressNotifDesc: String
        get() = if (language == "en") "Status of running backup" else "Status backup yang sedang berjalan"
    
    val customDaysInputError: String
        get() = if (language == "en") "Input must be between 1 and 365 days" else "Input harus antara 1 dan 365 hari"
    
    // Permission Revocation Warning
    val permissionRevokedWarning: String
        get() = if (language == "en") "Storage permission revoked. Please delete and re-add this folder." else "Izin penyimpanan dicabut. Silakan hapus dan tambahkan ulang folder ini."
    
    val autoDeleteNotif: String
        get() = "Auto Delete"
    val autoDeleteNotifDesc: String
        get() = if (language == "en") "Notification when local files are deleted" else "Notifikasi saat file lokal dihapus"
    
    val notificationInfo: String
        get() = if (language == "en") 
            "Backup notifications run as a foreground service to ensure backup is not interrupted by the system. This notification cannot be fully disabled while backup is running."
        else 
            "Notifikasi backup berjalan sebagai foreground service untuk memastikan backup tidak terhenti oleh sistem. Notifikasi ini tidak dapat dinonaktifkan sepenuhnya saat backup berjalan."
    
    // ============ HELP SUPPORT SCREEN ============
    val faqTitle: String
        get() = if (language == "en") "Frequently Asked Questions (FAQ)" else "Pertanyaan yang Sering Diajukan (FAQ)"
    
    val contactUs: String
        get() = if (language == "en") "Contact Us" else "Hubungi Kami"
    
    val contactUsDesc: String
        get() = if (language == "en") 
            "Still have questions or found an issue? Don't hesitate to contact us!"
        else 
            "Masih punya pertanyaan atau menemukan masalah? Jangan ragu untuk menghubungi kami!"
    
    val sendEmail: String
        get() = if (language == "en") "Send Email" else "Kirim Email"
    
    val quickTips: String
        get() = if (language == "en") "Quick Tips" else "Tips Cepat"

    val quickTipsContent: String
        get() = if (language == "en")
            "• Use WiFi for large file backups\n• Check backup history regularly\n• Store important files in more than one place\n• Check connection before large uploads"
        else
            "• Gunakan WiFi untuk backup file besar\n• Periksa riwayat backup secara berkala\n• Simpan file penting di lebih dari satu tempat\n• Cek koneksi internet sebelum upload besar"

    // ============ ABOUT APP SCREEN ============
    val aboutAppTitle: String
        get() = if (language == "en") "About App" else "Tentang Aplikasi"
    
    val version: String
        get() = if (language == "en") "Version" else "Versi"
    
    val legalDocuments: String
        get() = if (language == "en") "LEGAL DOCUMENTS" else "DOKUMEN LEGAL"
    
    val privacyPolicy: String
        get() = if (language == "en") "Privacy Policy" else "Kebijakan Privasi"
    
    val privacyPolicyDesc: String
        get() = if (language == "en") "How we handle your data" else "Bagaimana kami menangani data Anda"
    
    val termsOfService: String
        get() = if (language == "en") "Terms & Conditions" else "Syarat & Ketentuan"
    
    val termsOfServiceDesc: String
        get() = if (language == "en") "Terms of app usage" else "Ketentuan penggunaan aplikasi"
    
    val supportUs: String
        get() = if (language == "en") "Support Us" else "Dukung Kami"
    
    val supportUsDesc: String
        get() = if (language == "en") 
            "If you like this app, please rate and review on Play Store to help other users find us!"
        else 
            "Jika Anda menyukai aplikasi ini, berikan rating dan review di Play Store untuk membantu pengguna lain menemukan kami!"
    
    val rateOnPlayStore: String
        get() = if (language == "en") "Rate on Play Store" else "Beri Rating di Play Store"
    
    val madeWithLove: String
        get() = "Made with ❤️ in Indonesia"
    
    // ============ PRIVACY POLICY SCREEN ============
    val privacyPolicyTitle: String
        get() = if (language == "en") "Privacy Policy" else "Kebijakan Privasi"
    
    // ============ TERMS OF SERVICE SCREEN ============
    val termsOfServiceTitle: String
        get() = if (language == "en") "Terms & Conditions" else "Syarat & Ketentuan"
    
    // ============ BATTERY OPTIMIZATION ============
    val batteryOptTitle: String
        get() = if (language == "en") "Battery Optimization Enabled" else "Optimasi Baterai Aktif"
    
    val batteryOptDesc: String
        get() = if (language == "en") 
            "Auto backup may not run reliably. Tap to disable battery optimization for this app."
        else 
            "Backup otomatis mungkin tidak berjalan dengan baik. Ketuk untuk menonaktifkan optimasi baterai untuk aplikasi ini."
    
    // ============ PRIVACY POLICY CONTENT ============
    val ppIntro1: String
        get() = if (language == "en")
            "DriveAutoBackup (\"Application\") is developed by Nan. This Privacy Policy explains how we handle information when you use our Application."
        else
            "DriveAutoBackup (\"Aplikasi\") dikembangkan oleh Nan. Kebijakan Privasi ini menjelaskan bagaimana kami menangani informasi saat Anda menggunakan Aplikasi kami."
    
    val ppIntro2: String
        get() = if (language == "en")
            "By using this Application, you agree to the terms in this Privacy Policy."
        else
            "Dengan menggunakan Aplikasi ini, Anda menyetujui ketentuan dalam Kebijakan Privasi ini."
    
    val ppSection1Title: String
        get() = if (language == "en") "1. Information We Access" else "1. Informasi yang Kami Akses"
    
    val ppSection1Desc: String
        get() = if (language == "en")
            "This Application requires access to some information on your device to perform backup functions:"
        else
            "Aplikasi ini membutuhkan akses ke beberapa informasi di perangkat Anda untuk menjalankan fungsi backup:"
    
    val ppSection1Bullet1: String
        get() = if (language == "en") "Files and Folders: Access to files you choose to backup." else "File dan Folder: Akses ke file yang Anda pilih untuk di-backup."
    
    val ppSection1Bullet2: String
        get() = if (language == "en") "Google Account: For authentication to your Google Drive." else "Akun Google: Untuk autentikasi ke Google Drive milik Anda."
    
    val ppSection1Bullet3: String
        get() = if (language == "en") "Network Connection: To upload files to Google Drive." else "Koneksi Jaringan: Untuk meng-upload file ke Google Drive."
    
    val ppSection1Bullet4: String
        get() = if (language == "en") "Charging Status: For backup while charging feature." else "Status Pengisian Daya: Untuk fitur backup saat mengisi daya."
    
    val ppSection2Title: String
        get() = if (language == "en") "2. How We Use Information" else "2. Bagaimana Kami Menggunakan Informasi"
    
    val ppSection2Desc: String
        get() = if (language == "en") "All accessed information is only used for:" else "Semua informasi yang diakses hanya digunakan untuk:"
    
    val ppSection2Bullet1: String
        get() = if (language == "en") "Backing up files you choose to your Google Drive." else "Mencadangkan file yang Anda pilih ke Google Drive Anda."
    
    val ppSection2Bullet2: String
        get() = if (language == "en") "Storing app settings locally on your device." else "Menyimpan pengaturan aplikasi secara lokal di perangkat Anda."
    
    val ppSection2Bullet3: String
        get() = if (language == "en") "Displaying backup history in the app." else "Menampilkan riwayat backup di aplikasi."
    
    val ppSection3Title: String
        get() = if (language == "en") "3. Data Storage" else "3. Penyimpanan Data"
    
    val ppDataSafeTitle: String
        get() = if (language == "en") "✓ Your Data is Safe" else "✓ Data Anda Aman"
    
    val ppDataSafeDesc: String
        get() = if (language == "en")
            "Files go directly to your Google Drive. The developer does not store a separate copy on a server."
        else
            "File dikirim langsung ke Google Drive Anda. Pengembang tidak menyimpan salinan file di server sendiri."
    
    val ppLocalDataDesc: String
        get() = if (language == "en") "Data stored on your device:" else "Data yang disimpan di perangkat Anda:"
    
    val ppLocalDataBullet1: String
        get() = if (language == "en") "App settings (backup preferences)" else "Pengaturan aplikasi (preferensi backup)"
    
    val ppLocalDataBullet2: String
        get() = if (language == "en") "Backup history (file names, time, status)" else "Riwayat backup (nama file, waktu, status)"
    
    val ppLocalDataBullet3: String
        get() = if (language == "en") "List of folders selected for backup" else "Daftar folder yang dipilih untuk backup"
    
    val ppLocalDataNote: String
        get() = if (language == "en")
            "Verification records and upload sessions are stored on this device. File IDs and folder identifiers are used to match copies in Google Drive."
        else
            "Bukti verifikasi dan sesi transfer tersimpan di perangkat. ID file dan penanda sumber folder digunakan untuk mencocokkan salinan di Google Drive."
    
    val ppSection4Title: String
        get() = if (language == "en") "4. Data Security" else "4. Keamanan Data"
    
    val ppSecurityBullet1: String
        get() = if (language == "en")
            "Authentication uses official OAuth 2.0 from Google. We never see or store your Google password."
        else
            "Autentikasi menggunakan OAuth 2.0 resmi dari Google. Kami tidak pernah melihat atau menyimpan password Google Anda."
    
    val ppSecurityBullet2: String
        get() = if (language == "en")
            "Data transfer to Google Drive uses industry-standard HTTPS/TLS encryption."
        else
            "Transfer data ke Google Drive menggunakan enkripsi HTTPS/TLS standar industri."
    
    val ppSecurityBullet3: String
        get() = if (language == "en")
            "The app has no backend server - all operations run directly between your device and Google Drive."
        else
            "Aplikasi tidak memiliki server backend - semua operasi berjalan langsung antara perangkat Anda dan Google Drive."
    
    val ppSection5Title: String
        get() = if (language == "en") "5. Third Party Services" else "5. Layanan Pihak Ketiga"
    
    val ppSection5Desc: String
        get() = if (language == "en")
            "This app uses Google Drive services for backup storage. Data you upload to Google Drive is subject to Google's Privacy Policy. We recommend you read Google's privacy policy at: https://policies.google.com/privacy"
        else
            "Aplikasi ini menggunakan layanan Google Drive untuk penyimpanan backup. Data yang Anda upload ke Google Drive tunduk pada Kebijakan Privasi Google. Kami menyarankan Anda untuk membaca kebijakan privasi Google di: https://policies.google.com/privacy"
    
    val ppSection6Title: String
        get() = if (language == "en") "6. Your Rights" else "6. Hak Anda"
    
    val ppSection6Desc: String
        get() = if (language == "en") "You have the right to:" else "Anda memiliki hak untuk:"
    
    val ppRightsBullet1: String
        get() = if (language == "en")
            "Delete local app data anytime by clearing cache or uninstalling the app."
        else
            "Menghapus data lokal aplikasi kapan saja dengan menghapus cache atau uninstall aplikasi."
    
    val ppRightsBullet2: String
        get() = if (language == "en")
            "Revoke app access to Google Drive through your Google account settings."
        else
            "Mencabut akses aplikasi ke Google Drive melalui pengaturan akun Google Anda."
    
    val ppRightsBullet3: String
        get() = if (language == "en") "Delete backup files in Google Drive anytime." else "Menghapus file backup di Google Drive kapan saja."
    
    val ppSection7Title: String
        get() = if (language == "en") "7. Policy Changes" else "7. Perubahan Kebijakan"
    
    val ppSection7Desc: String
        get() = if (language == "en")
            "We may update this Privacy Policy from time to time. Changes will be notified through app updates."
        else
            "Kami dapat memperbarui Kebijakan Privasi ini dari waktu ke waktu. Perubahan akan diberitahukan melalui pembaruan aplikasi."
    
    val ppSection8Title: String
        get() = if (language == "en") "8. Contact Us" else "8. Hubungi Kami"
    
    val ppSection8Desc: String
        get() = if (language == "en")
            "If you have questions about this Privacy Policy, please contact us at:"
        else
            "Jika Anda memiliki pertanyaan tentang Kebijakan Privasi ini, silakan hubungi kami melalui:"
    
    // ============ TERMS OF SERVICE CONTENT ============
    val tosIntro: String
        get() = if (language == "en")
            "Welcome to DriveAutoBackup. By downloading, installing, or using this application, you agree to be bound by the following Terms and Conditions."
        else
            "Selamat datang di DriveAutoBackup. Dengan mengunduh, menginstal, atau menggunakan aplikasi ini, Anda menyetujui untuk terikat dengan Syarat dan Ketentuan berikut."
    
    val tosSection1Title: String
        get() = if (language == "en") "1. Acceptance of Terms" else "1. Penerimaan Syarat"
    
    val tosSection1Desc: String
        get() = if (language == "en")
            "By using the Application, you represent that you have read, understood, and agree to these Terms and Conditions. If you do not agree to these terms, please do not use the Application."
        else
            "Dengan menggunakan Aplikasi, Anda menyatakan bahwa Anda telah membaca, memahami, dan menyetujui Syarat dan Ketentuan ini. Jika Anda tidak menyetujui syarat ini, harap tidak menggunakan Aplikasi."
    
    val tosSection2Title: String
        get() = if (language == "en") "2. Service Description" else "2. Deskripsi Layanan"
    
    val tosSection2Desc: String
        get() = if (language == "en") "DriveAutoBackup is an application that allows you to:" else "DriveAutoBackup adalah aplikasi yang memungkinkan Anda untuk:"
    
    val tosSection2Bullet1: String
        get() = if (language == "en") "Backup files from local device storage to Google Drive." else "Mencadangkan file dari penyimpanan lokal perangkat ke Google Drive."
    
    val tosSection2Bullet2: String
        get() = if (language == "en") "Set automatic backup schedules." else "Mengatur jadwal backup otomatis."
    
    val tosSection2Bullet3: String
        get() = if (language == "en") "Manage backup settings according to your preferences." else "Mengelola pengaturan backup sesuai preferensi Anda."
    
    val tosSection3Title: String
        get() = if (language == "en") "3. Google Account Usage" else "3. Penggunaan Akun Google"
    
    val tosSection3Desc: String
        get() = if (language == "en")
            "This application requires a Google account to access Google Drive. You are responsible for:"
        else
            "Aplikasi ini membutuhkan akun Google untuk mengakses Google Drive. Anda bertanggung jawab untuk:"
    
    val tosSection3Bullet1: String
        get() = if (language == "en") "Maintaining the security of your Google account." else "Menjaga keamanan akun Google Anda."
    
    val tosSection3Bullet2: String
        get() = if (language == "en") "Ensuring you have sufficient storage quota in Google Drive." else "Memastikan Anda memiliki kuota penyimpanan yang cukup di Google Drive."
    
    val tosSection3Bullet3: String
        get() = if (language == "en") "Complying with Google's Terms of Service." else "Mematuhi Syarat Layanan Google."
    
    val tosSection4Title: String
        get() = if (language == "en") "4. User Responsibility" else "4. Tanggung Jawab Pengguna"
    
    val tosSection4Desc: String
        get() = if (language == "en") "As a user, you agree to:" else "Sebagai pengguna, Anda setuju untuk:"
    
    val tosSection4Bullet1: String
        get() = if (language == "en") "Use the Application in accordance with applicable laws." else "Menggunakan Aplikasi sesuai dengan hukum yang berlaku."
    
    val tosSection4Bullet2: String
        get() = if (language == "en") "Not misuse the Application for illegal purposes." else "Tidak menyalahgunakan Aplikasi untuk tujuan ilegal."
    
    val tosSection4Bullet3: String
        get() = if (language == "en") "Be responsible for files you choose to backup." else "Bertanggung jawab atas file yang Anda pilih untuk di-backup."
    
    val tosSection4Bullet4: String
        get() = if (language == "en") "Make additional backups for your important files." else "Membuat backup tambahan untuk file penting Anda."
    
    val tosSection5Title: String
        get() = if (language == "en") "5. Limitation of Liability" else "5. Batasan Tanggung Jawab"
    
    val tosImportantTitle: String
        get() = if (language == "en") "⚠️ Important" else "⚠️ Penting"
    
    val tosImportantDesc: String
        get() = if (language == "en")
            "Application is provided \"as is\" without any warranty. Developer is not responsible for data loss, damage, or losses arising from use of the Application."
        else
            "Aplikasi disediakan \"sebagaimana adanya\" tanpa jaminan apapun. Developer tidak bertanggung jawab atas kehilangan data, kerusakan, atau kerugian yang timbul dari penggunaan Aplikasi."
    
    val tosSection5Desc: String
        get() = if (language == "en") "Developer is not responsible for:" else "Developer tidak bertanggung jawab atas:"
    
    val tosSection5Bullet1: String
        get() = if (language == "en") "Backup failures due to network or Google server issues." else "Kegagalan backup akibat masalah jaringan atau server Google."
    
    val tosSection5Bullet2: String
        get() = if (language == "en") "Data loss due to user error." else "Kehilangan data akibat kesalahan pengguna."
    
    val tosSection5Bullet3: String
        get() = if (language == "en") "Problems arising from Auto Delete settings." else "Masalah yang timbul dari pengaturan Auto Delete."
    
    val tosSection5Bullet4: String
        get() = if (language == "en") "Google Drive service disruptions." else "Gangguan layanan Google Drive."
    
    val tosSection6Title: String
        get() = if (language == "en") "6. Auto Delete Feature" else "6. Fitur Auto Delete"
    
    val tosSection6Desc: String
        get() = if (language == "en")
            "If you enable the Auto Delete feature, local files will be automatically deleted after successfully uploading to Google Drive. By enabling this feature, you understand and accept the risk of losing local files."
        else
            "Jika Anda mengaktifkan fitur Auto Delete, file lokal akan dihapus secara otomatis setelah berhasil di-upload ke Google Drive. Dengan mengaktifkan fitur ini, Anda memahami dan menerima risiko kehilangan file lokal."
    
    val tosSection6Bullet1: String
        get() = if (language == "en") 
            "Security verification system (Safety Check) is always automatically active to ensure files in Google Drive are valid (size, SHA-256 & MD5) before local files are deleted."
        else 
            "Sistem verifikasi keamanan (Safety Check) selalu aktif secara otomatis untuk memastikan file di Google Drive valid (ukuran, SHA-256 & MD5) sebelum file lokal dihapus."
    
    val tosSection6Bullet2: String
        get() = if (language == "en") "Developer is not responsible for deleted files." else "Developer tidak bertanggung jawab atas file yang terhapus."
    
    val tosSection7Title: String
        get() = if (language == "en") "7. Intellectual Property Rights" else "7. Hak Kekayaan Intelektual"
    
    val tosSection7Desc: String
        get() = if (language == "en")
            "The Application, including design, code, icons, and content are owned by Developer and protected by copyright law. You are not permitted to copy, modify, or distribute the Application without written permission."
        else
            "Aplikasi, termasuk desain, kode, ikon, dan konten adalah milik Developer dan dilindungi oleh hukum hak cipta. Anda tidak diperkenankan untuk menyalin, memodifikasi, atau mendistribusikan Aplikasi tanpa izin tertulis."
    
    val tosSection8Title: String
        get() = if (language == "en") "8. Changes to Terms" else "8. Perubahan Syarat"
    
    val tosSection8Desc: String
        get() = if (language == "en")
            "Developer reserves the right to change these Terms and Conditions at any time. Changes will be effective immediately after being posted in the Application. Use of the Application after changes indicates your acceptance of the updated terms."
        else
            "Developer berhak mengubah Syarat dan Ketentuan ini kapan saja. Perubahan akan efektif segera setelah diposting dalam Aplikasi. Penggunaan Aplikasi setelah perubahan menunjukkan penerimaan Anda terhadap syarat yang diperbarui."
    
    val tosSection9Title: String
        get() = if (language == "en") "9. Governing Law" else "9. Hukum yang Berlaku"
    
    val tosSection9Desc: String
        get() = if (language == "en")
            "These Terms and Conditions are governed by and construed in accordance with the laws of the Republic of Indonesia. Any disputes will be resolved through deliberation for consensus."
        else
            "Syarat dan Ketentuan ini diatur oleh dan ditafsirkan sesuai dengan hukum Republik Indonesia. Setiap perselisihan akan diselesaikan melalui musyawarah untuk mufakat."
    
    val tosSection10Title: String
        get() = if (language == "en") "10. Contact Us" else "10. Hubungi Kami"
    
    val tosSection10Desc: String
        get() = if (language == "en") "For questions about these Terms and Conditions:" else "Untuk pertanyaan mengenai Syarat dan Ketentuan ini:"
    
    // ============ HELP SUPPORT FAQ CONTENT (full translations) ============
    val faqHelpQ1: String
        get() = if (language == "en") "How do I choose folders to backup?" else "Bagaimana cara memilih folder untuk di-backup?"
    
    val faqHelpA1: String
        get() = if (language == "en")
            "Open the 'Folders' tab, tap the '+ Add Folder' button, then select the folder you want to backup from your device storage."
        else
            "Buka tab 'Folders', ketuk tombol '+ Tambah Folder', lalu pilih folder yang ingin di-backup dari penyimpanan perangkat Anda."
    
    val faqHelpQ2: String
        get() = if (language == "en") "Does backup run automatically?" else "Apakah backup berjalan otomatis?"
    
    val faqHelpA2: String
        get() = if (language == "en")
            "Yes! After you enable a folder for backup, the app will automatically backup new files according to the schedule you set in Settings > Backup Schedule."
        else
            "Ya! Setelah Anda mengaktifkan folder untuk backup, aplikasi akan secara otomatis mem-backup file baru sesuai jadwal yang Anda tentukan di Pengaturan > Jadwal Backup."
    

    
    val faqHelpQ4: String
        get() = if (language == "en") "How does Auto Delete work?" else "Bagaimana cara kerja Auto Delete?"
    
    val faqHelpA4: String
        get() = if (language == "en") 
            "If enabled, local files will be automatically deleted after successful upload to Google Drive. Deletion occurs at least 1 day after upload is complete, according to the duration you set.\n\nBefore deletion, the system verifies file size and data integrity (MD5) to ensure the file is safely stored in Google Drive. If verification fails, the local file will not be deleted."
        else 
            "Jika diaktifkan, file lokal akan otomatis dihapus setelah berhasil di-upload ke Google Drive. Penghapusan dilakukan minimal 1 hari setelah upload selesai, sesuai durasi yang Anda atur.\n\nSebelum penghapusan, sistem memverifikasi ukuran dan integritas data (MD5) untuk memastikan file tersimpan dengan aman di Google Drive. Jika verifikasi gagal, file lokal tidak akan dihapus."
    
    val faqHelpQ5: String
        get() = if (language == "en") "Will files deleted from Google Drive be re-uploaded?" else "Apakah file yang dihapus dari Google Drive akan di-upload ulang?"
    
    val faqHelpA5: String
        get() = if (language == "en")
            "Yes, if the local source still exists and matches the filters. A five-minute grace period applies after upload. Deleting a local file does not delete its Drive copy."
        else
            "Ya, jika sumber lokal masih ada dan lolos filter. File yang baru diunggah memiliki masa tunggu lima menit. Menghapus file di HP tidak menghapus salinan Drive."
    
    val faqHelpQ6: String
        get() = if (language == "en") "Why isn't backup running?" else "Mengapa backup tidak berjalan?"
    
    val faqHelpA6: String
        get() = if (language == "en")
            "Check settings:\n• Make sure folder is enabled (toggle ON)\n• If 'WiFi only' is active, make sure connected to WiFi\n• If 'Only while charging' is active, make sure phone is charging\n• Check file type filter, your file may not be included\n• Make sure storage permission is granted"
        else
            "Periksa pengaturan:\n• Pastikan folder sudah diaktifkan (toggle ON)\n• Jika 'Hanya saat WiFi' aktif, pastikan terhubung ke WiFi\n• Jika 'Hanya saat mengisi daya' aktif, pastikan HP sedang di-charge\n• Periksa filter tipe file, mungkin file Anda tidak termasuk\n• Pastikan izin penyimpanan sudah diberikan"
    
    val faqHelpQ7: String
        get() = if (language == "en") "Where are backup files stored in Google Drive?" else "Di mana file backup disimpan di Google Drive?"
    
    val faqHelpA7: String
        get() = if (language == "en")
            "All backup files are stored in the 'DriveAutoBackup' folder in your Google Drive. Identically named sources can receive different suffixes."
        else
            "Semua file backup disimpan di folder 'DriveAutoBackup' di Google Drive Anda. Folder dengan nama sama dapat diberi akhiran untuk membedakan sumber."
    
    val faqHelpQ8: String
        get() = if (language == "en") "Can I rename the backup folder in Google Drive?" else "Bolehkah saya mengubah nama folder backup di Google Drive?"

    val faqHelpA8: String
        get() = if (language == "en")
            "Yes, you can. You are free to rename or move the main backup folder in Google Drive. The app can still find it, even after you reinstall the app."
        else
            "Ya, boleh. Anda bebas mengubah nama atau memindahkan folder utama backup di Google Drive. Aplikasi tetap dapat menemukannya kembali, bahkan setelah aplikasi diinstal ulang."

    val faqHelpQ9: String
        get() = if (language == "en") "How much Google Drive quota is used?" else "Berapa kuota Google Drive yang digunakan?"

    val faqHelpA9: String
        get() = if (language == "en")
            "You can see quota usage in the 'Account' tab. Free Google Drive provides 15 GB which is shared with Gmail and Google Photos."
        else
            "Anda bisa melihat penggunaan kuota di tab 'Account'. Google Drive gratis menyediakan 15 GB yang dibagi dengan Gmail dan Google Photos."

    val faqHelpQ10: String
        get() = if (language == "en") "Is my data sent to other servers?" else "Apakah data saya dikirim ke server lain?"

    val faqHelpA10: String
        get() = if (language == "en")
            "No! Your data is only stored on your local device and your personal Google Drive. We do not collect or store your data on any servers."
        else
            "Tidak! Data Anda hanya tersimpan di perangkat lokal dan Google Drive pribadi Anda. Kami tidak mengumpulkan atau menyimpan data Anda di server manapun."

    val faqHelpQ11: String
        get() = if (language == "en") "How do I stop backup?" else "Bagaimana cara menghentikan backup?"

    val faqHelpA11: String
        get() = if (language == "en")
            "There are several ways:\n• Turn off folder toggle in 'Folders' tab\n• Logout from Google account in 'Account' tab\n• Uninstall the app"
        else
            "Ada beberapa cara:\n• Matikan toggle folder di tab 'Folders'\n• Logout dari akun Google di tab 'Account'\n• Uninstall aplikasi"

    val faqHelpQ12: String
        get() = if (language == "en") "Does backup drain battery?" else "Apakah backup menguras baterai?"

    val faqHelpA12: String
        get() = if (language == "en")
            "The app is optimized for battery saving. Use the 'Only while charging' option if concerned about battery."
        else
            "Aplikasi dioptimalkan untuk hemat baterai. Gunakan opsi 'Hanya saat mengisi daya' jika khawatir tentang baterai."

    // ============ NOTIFICATION STRINGS ============
    val notifChannelName: String
        get() = if (language == "en") "Backup Progress" else "Progress Backup"

    val notifChannelComplete: String
        get() = if (language == "en") "Backup Complete" else "Backup Selesai"

    val notifChannelPaused: String
        get() = if (language == "en") "Backup Paused" else "Backup Dijeda"

    val notifProgressTitle: String
        get() = if (language == "en") "Backup in Progress" else "Backup Berjalan"

    val notifCheckingFiles: String
        get() = if (language == "en") "Checking files..." else "Memeriksa file..."

    val notifCheckingDrive: String
        get() = if (language == "en") "Backup paused - Could not check Drive" else "Backup dijeda - Tidak bisa cek Drive"

    val notifPauseTitle: String
        get() = if (language == "en") "Backup Paused" else "Backup Dijeda"

    val notifPauseText: String
        get() = if (language == "en") "Waiting for internet connection..." else "Woops, Pause dulu! Nanti kita ulangi"

    val notifWaitingNet: String
        get() = if (language == "en") "Waiting for internet connection to resume" else "Menunggu koneksi internet untuk melanjutkan backup"

    fun notifWaitingNetWithProgress(success: Int, failed: Int): String =
        if (language == "en") "Waiting for internet. So far: $success done, $failed failed"
        else "Menunggu koneksi internet. Sementara: $success sukses, $failed gagal"

    fun notifUploading(fileName: String): String =
        if (language == "en") "Uploading $fileName" else "Mengupload $fileName"

    fun notifUpdating(fileName: String): String =
        if (language == "en") "Updating $fileName" else "Memperbarui $fileName"

    fun notifResuming(fileName: String, uploaded: String, total: String): String =
        if (language == "en") "Resuming $fileName ($uploaded/$total)"
        else "Melanjutkan $fileName ($uploaded/$total)"

    val notifCompleteTitle: String
        get() = if (language == "en") "Backup Complete" else "Backup Selesai"

    val notifCompleteWithErrorTitle: String
        get() = if (language == "en") "Backup Complete with Errors" else "Backup Selesai dengan Error"

    fun notifCompleteText(success: Int): String =
        if (language == "en") "$success file(s) uploaded successfully"
        else "$success file berhasil di-upload"

    fun notifCompleteWithErrorText(success: Int, failed: Int): String =
        if (language == "en") "$success succeeded, $failed failed"
        else "$success sukses, $failed gagal"
    
    // ============ FOLDER SETTINGS ============
    val folderSettings: String
        get() = if (language == "en") "Folder Settings" else "Pengaturan Folder"
    
    val useGlobalSettings: String
        get() = if (language == "en") "Use Global Settings" else "Gunakan Pengaturan Global"
    
    val useGlobalSettingsDesc: String
        get() = if (language == "en") "When enabled, this folder uses settings from the Settings page" else "Jika aktif, folder ini menggunakan pengaturan dari halaman Pengaturan"
    
    val customSettings: String
        get() = if (language == "en") "Custom" else "Kustom"
    
    val globalSettingsLabel: String
        get() = if (language == "en") "Global settings" else "Pengaturan global"
    
    val settings: String
        get() = if (language == "en") "Settings" else "Pengaturan"
    
    val refresh: String
        get() = if (language == "en") "Refresh" else "Perbarui"
    
    val delete: String
        get() = if (language == "en") "Delete" else "Hapus"
    
    val save: String
        get() = if (language == "en") "Save" else "Simpan"
    
    val allTypes: String
        get() = if (language == "en") "All types" else "Semua tipe"
    
    val autoDeleteOff: String
        get() = if (language == "en") "No" else "Tidak"
    
    fun typesCount(count: Int): String =
        if (language == "en") "$count types" else "$count tipe"
    
    fun autoDeleteDays(days: Long): String =
        if (language == "en") "$days days" else "$days hari"
}
