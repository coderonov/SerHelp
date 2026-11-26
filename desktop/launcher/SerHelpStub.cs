using System;
using System.Diagnostics;
using System.IO;
using System.Reflection;
using System.Windows.Forms;

internal static class SerHelpStub
{
    private const string ResourceName = "SerHelp-all.jar";
    private const string CachedJarName = "SerHelp-0.1.2.jar";

    [STAThread]
    private static void Main(string[] args)
    {
        try
        {
            string localAppData = Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData);
            string cacheDir = Path.Combine(localAppData, "SerHelp", "cache");
            Directory.CreateDirectory(cacheDir);
            string jarPath = Path.Combine(cacheDir, CachedJarName);

            Assembly asm = Assembly.GetExecutingAssembly();
            using (Stream resStream = asm.GetManifestResourceStream(ResourceName))
            {
                if (resStream == null)
                {
                    MessageBox.Show("Embedded application resource not found.", "SerHelp",
                        MessageBoxButtons.OK, MessageBoxIcon.Error);
                    return;
                }

                bool needsExtract = !File.Exists(jarPath) || new FileInfo(jarPath).Length != resStream.Length;
                if (needsExtract)
                {
                    using (FileStream fs = new FileStream(jarPath, FileMode.Create, FileAccess.Write, FileShare.None))
                    {
                        resStream.CopyTo(fs);
                    }
                }
            }

            string javaw = FindJavaw();
            if (javaw == null)
            {
                MessageBox.Show(
                    "Java 17+ (javaw.exe) was not found.\nPlease install Java 17 or newer.",
                    "SerHelp", MessageBoxButtons.OK, MessageBoxIcon.Error);
                return;
            }

            var psi = new ProcessStartInfo
            {
                FileName = javaw,
                Arguments = "-Dfile.encoding=UTF-8 -jar \"" + jarPath + "\"",
                UseShellExecute = false,
                CreateNoWindow = true
            };
            Process.Start(psi);
        }
        catch (Exception ex)
        {
            MessageBox.Show("Failed to start SerHelp:\n" + ex.Message, "SerHelp",
                MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }

    private static string FindJavaw()
    {
        string javaHome = Environment.GetEnvironmentVariable("JAVA_HOME");
        if (!string.IsNullOrEmpty(javaHome))
        {
            string candidate = Path.Combine(javaHome, "bin", "javaw.exe");
            if (File.Exists(candidate)) return candidate;
        }

        string pathEnv = Environment.GetEnvironmentVariable("PATH") ?? "";
        foreach (string dir in pathEnv.Split(';'))
        {
            if (string.IsNullOrWhiteSpace(dir)) continue;
            try
            {
                string candidate = Path.Combine(dir.Trim(), "javaw.exe");
                if (File.Exists(candidate)) return candidate;
            }
            catch { }
        }

        string pfJava = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles), "Java");
        if (Directory.Exists(pfJava))
        {
            foreach (string sub in Directory.GetDirectories(pfJava))
            {
                string candidate = Path.Combine(sub, "bin", "javaw.exe");
                if (File.Exists(candidate)) return candidate;
            }
        }
        return null;
    }
}
