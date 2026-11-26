package com.coderonov.serhelp.desktop;

import com.coderonov.serhelp.desktop.model.ProcessItem;
import com.coderonov.serhelp.desktop.model.ServerModel;
import com.coderonov.serhelp.desktop.model.TelemetryData;
import com.coderonov.serhelp.desktop.ssh.ProcessFetcher;
import com.coderonov.serhelp.desktop.ssh.TelemetryParser;
import com.coderonov.serhelp.desktop.storage.CryptoManager;
import com.coderonov.serhelp.desktop.storage.ServerStorage;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.util.List;

import static org.junit.Assert.*;

public class DesktopCoreTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void testTelemetryParserLinux() {
        TelemetryParser parser = new TelemetryParser();
        String sample1 = "CPUSTAT:cpu  1000 0 500 8500 0 0 0 0\n"
                + "MEM:2147483648 4294967296\n"
                + "DISK:10737418240 21474836480 50%\n"
                + "LOAD:0.42 0.35 0.28\n"
                + "OS:Ubuntu 24.04 LTS\n"
                + "IP:10.0.0.5\n"
                + "TOP_BEGIN\n"
                + "  PID COMMAND         %CPU %MEM\n"
                + " 1234 java            45.2 12.1\n"
                + "TOP_END\n";
        TelemetryData d1 = parser.parse(sample1);
        assertEquals(Integer.valueOf(50), d1.ramPercent);
        assertEquals(Integer.valueOf(50), d1.diskPercent);
        assertEquals("0.42", d1.load1);
        assertEquals("Ubuntu 24.04 LTS", d1.os);
        assertEquals("10.0.0.5", d1.ip);
        assertEquals(1, d1.topProcesses.size());
        assertEquals("java", d1.topProcesses.get(0).name);

String sample2 = "CPUSTAT:cpu  1200 0 600 9200 0 0 0 0\n";
        TelemetryData d2 = parser.parse(sample2);
        assertNotNull(d2.cpuPercent);
        assertEquals(Integer.valueOf(30), d2.cpuPercent);
    }

    @Test
    public void testProcessFetcherParsing() {
        String raw = "  PID COMMAND         %CPU %MEM   RSS\n"
                + "  421 nginx            1.5  0.8 32768\n"
                + " 9999|pwsh|12.4|128.0\n";
        List<ProcessItem> items = ProcessFetcher.parseOutput(raw);
        assertEquals(2, items.size());
        assertEquals("nginx", items.get(0).name);
        assertEquals("1.5%", items.get(0).cpuLabel);
        assertEquals("pwsh", items.get(1).name);
        assertEquals("12.4s", items.get(1).cpuLabel);
    }

    @Test
    public void testCryptoAndStorageRoundTrip() throws Exception {
        ServerStorage.setDataDirForTesting(tmp.newFolder("serhelp").toPath());
        String secret = "p@ssw0rd!_тест";
        String enc = CryptoManager.encrypt(secret);
        assertNotEquals(secret, enc);
        assertEquals(secret, CryptoManager.decrypt(enc));

        ServerModel m = new ServerModel("Prod", "192.168.1.10", 2222, "admin", secret, "Main");
        ServerStorage.saveOrUpdate(m);
        List<ServerModel> loaded = ServerStorage.loadServers();
        assertEquals(1, loaded.size());
        assertEquals("Prod", loaded.get(0).getName());
        assertEquals(secret, loaded.get(0).getPassword());
    }
}
