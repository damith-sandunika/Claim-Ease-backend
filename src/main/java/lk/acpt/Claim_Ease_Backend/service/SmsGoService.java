package lk.acpt.Claim_Ease_Backend.service;

import lk.acpt.Claim_Ease_Backend.entity.Claim;
import lk.acpt.Claim_Ease_Backend.entity.User;

public interface SmsGoService {
    void sendSmsAsync(User recipient, Claim claim, String eventCode, String message);
}
