# Mousa Safi Smart File Organizer
Windows 10/11, Windows desktop .NET Framework 4.x.
Run the EXE from the extracted ZIP. No installation or PowerShell terminal is required.
Connect an unlocked Android/Samsung phone using a USB data cable, select File transfer (MTP), choose the phone internal-storage folder, preview and select files, then organize.
Phone files are copied to a local backup and checked for reported size before Windows Shell moves them to Safi_Organized. Actual MTP compatibility and transfer behavior depends on the device and requires a physical test. If a move cannot be verified, the application stops and retains the backup. Do not disconnect USB during an operation. Do not select system directories.
Large file threshold: 100 MiB. Same-size candidates are not verified duplicates. The app never automatically deletes duplicates. Local file moves use no overwrites and hash checks for undo. The session undo is not a general disaster recovery solution; persistent local logs and phone backups remain in LocalApplicationData.
No telemetry, accounts, remote analysis, uploads or internet dependency are implemented. Do not select network paths or sync folders. Windows/third-party backup or sync software is independent of the organizer.
The executable is not code-signed. Verify its SHA256 with the SHA256.txt file. Test on an expendable test folder before bulk use. The automated tests do not connect to a real phone.
