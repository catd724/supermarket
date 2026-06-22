# Administrator Password Reset Guide (CMD)

This guide explains how a database administrator or developer can manually reset a user's password in the Enterprise Supermarket Management System (ESMS) using only the Windows Command Prompt (cmd).

Because the application uses **BCrypt** to encrypt (hash) passwords for security, you cannot simply update the database with a plain-text password. You must generate the BCrypt hash first, and then inject it into the database.

## Prerequisites
* Windows Command Prompt (`cmd.exe`)
* Java Development Kit (JDK) installed (provides `jshell`)
* SQL Server installed with Windows Authentication enabled
* The `jBCrypt` library downloaded via Maven (which happens automatically when you build the project).

---

## Step 1: Generate the BCrypt Hash

We will use Java's interactive command-line tool, **JShell**, to dynamically load the BCrypt library and hash your new password.

1. Open your Command Prompt (`cmd`).
2. Type or paste the following one-line command. 
   > **Note:** Replace `MyNewPassword123` with the password you actually want to set.

```cmd
echo System.out.print(org.mindrot.jbcrypt.BCrypt.hashpw("MyNewPassword123", org.mindrot.jbcrypt.BCrypt.gensalt())); > temp.jsh & jshell --class-path "%USERPROFILE%\.m2\repository\org\mindrot\jbcrypt\0.4\jbcrypt-0.4.jar" -q temp.jsh & del temp.jsh
```

3. Press **Enter**. The command will pause for a second while JShell spins up, and then it will print a string that looks similar to this:
   `$2a$10$wO3t4hD5zI4.3s2s2p2.3e0p2x2x2x2x2x2x2x2x2x2x2x2x2x`
4. **Copy this hash.** You will need it for the next step.

---

## Step 2: Update the Database

Now we will use the **`sqlcmd`** utility to connect to the SQL Server database and update the user's record with the hash.

1. In the same Command Prompt window, type the following command. 
   > **Note:** Replace `PASTE_YOUR_HASH_HERE` with the exact hash you copied in Step 1. You can also change the `Username` from `admin` to whoever's password you are resetting.

```cmd
sqlcmd -S localhost -d ESMS -E -Q "UPDATE dbo.Users SET PasswordHash = 'PASTE_YOUR_HASH_HERE' WHERE Username = 'admin';"
```

### Understanding the Command:
* `sqlcmd`: The SQL Server command-line utility.
* `-S localhost`: Targets the SQL Server running on your local machine.
* `-d ESMS`: Specifies the specific database to use.
* `-E`: Tells SQL Server to log in using your current Windows User Account (Trusted Authentication).
* `-Q "..."`: Executes the SQL query provided in quotes and exits immediately.

2. Press **Enter**. 
3. If the command is successful, the console will print:
   `(1 rows affected)`

## Verification
You are done! You can now launch the ESMS Java application (or the `.exe` file) and successfully log in using the new plain-text password (`MyNewPassword123`) that you hashed in Step 1.
