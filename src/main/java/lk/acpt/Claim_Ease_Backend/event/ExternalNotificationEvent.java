package lk.acpt.Claim_Ease_Backend.event;

import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.User;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ExternalNotificationEvent {
    private final User recipient;
    private final Claim claim;
    private final String eventCode;
    private final boolean sendEmail;
    private final String emailSubject;
    private final String emailBody;
    private final boolean sendSms;
    private final String smsBody;
}
