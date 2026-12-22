package com.helpdesk.controllers;

import com.helpdesk.dto.scan.MyComputer;
import com.helpdesk.dto.scan.ScanCreated;
import com.helpdesk.dto.scan.ScanStatus;
import com.helpdesk.security.AuthenticatedUser;
import com.helpdesk.services.ComputerScanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.HtmlUtils;

@Tag(name = "My computer")
@RestController
@RequestMapping("/api/my-computer")
public class MyComputerController {

    private final ComputerScanService scanService;
    private final String publicUrl;

    public MyComputerController(ComputerScanService scanService, @Value("${app.public-url:}") String publicUrl) {
        this.scanService = scanService;
        this.publicUrl = publicUrl;
    }

    @Operation(summary = "Scanned computers assigned to the signed-in user")
    @GetMapping
    public List<MyComputer> mine(@AuthenticationPrincipal AuthenticatedUser user) {
        return scanService.computersOf(user);
    }

    @Operation(summary = "Start a scan: returns a one-time code for the agent")
    @PostMapping("/scans")
    @ResponseStatus(HttpStatus.CREATED)
    public ScanCreated start(@AuthenticationPrincipal AuthenticatedUser user) {
        return scanService.start(user);
    }

    @GetMapping("/scans/{id}")
    public ScanStatus status(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser user) {
        return scanService.status(id, user);
    }

    /** L'agent de l'utilisateur ne reçoit que l'adresse du site, jamais la clé partagée. */
    @Operation(summary = "Download the Windows agent, set up for this server")
    @GetMapping("/agent")
    public ResponseEntity<byte[]> agent() throws IOException {
        String server = publicUrl.isBlank() ? ServletUriComponentsBuilder.fromCurrentContextPath().toUriString() : publicUrl;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("HelpDeskAgent.exe"));
            zip.write(new ClassPathResource("agent/HelpDeskAgent.exe").getContentAsByteArray());
            zip.putNextEntry(new ZipEntry("HelpDeskAgent.exe.config"));
            zip.write("""
                    <?xml version="1.0" encoding="utf-8"?>
                    <configuration>
                      <startup>
                        <supportedRuntime version="v4.0" sku=".NETFramework,Version=v4.8" />
                      </startup>
                      <appSettings>
                        <add key="ServerUrl" value="%s" />
                      </appSettings>
                    </configuration>
                    """.formatted(HtmlUtils.htmlEscape(server)).getBytes(StandardCharsets.UTF_8));
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"HelpDeskAgent.zip\"")
                .header(HttpHeaders.CONTENT_TYPE, "application/zip")
                .body(bytes.toByteArray());
    }
}
