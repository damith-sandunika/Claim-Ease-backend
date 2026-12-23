package lk.acpt.Claim_Ease_Backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "document_layouts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentLayout {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "layout_code", nullable = false, unique = true, length = 60)
    private String layoutCode;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 300)
    private String description;

    @Column(nullable = false, length = 30)
    private String category; // POLICY or CLAIM

    @Column(name = "stage_label", length = 80)
    private String stageLabel;

    @Column(name = "page_size", nullable = false, length = 20)
    @Builder.Default
    private String pageSize = "A4";

    @Column(name = "accent_color", nullable = false, length = 20)
    @Builder.Default
    private String accentColor = "#1d4ed8";

    @Column(name = "show_logo", nullable = false)
    @Builder.Default
    private Boolean showLogo = true;

    @Column(name = "show_border", nullable = false)
    @Builder.Default
    private Boolean showBorder = true;

    @Column(name = "footer_text", length = 300)
    private String footerText;

    @Column(name = "blocks_json", nullable = false, columnDefinition = "LONGTEXT")
    private String blocksJson;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = Instant.now();
        if (this.pageSize == null) this.pageSize = "A4";
        if (this.accentColor == null) this.accentColor = "#1d4ed8";
        if (this.showLogo == null) this.showLogo = true;
        if (this.showBorder == null) this.showBorder = true;
        if (this.isActive == null) this.isActive = true;
    }
}
