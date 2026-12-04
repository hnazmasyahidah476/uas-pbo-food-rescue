package foodrescue.storage;

import foodrescue.model.Distribution;
import foodrescue.model.DistributionRequest;
import foodrescue.model.Donation;
import foodrescue.model.FoodItem;
import foodrescue.model.RejectedFoodRecord;
import foodrescue.model.User;
import foodrescue.model.Volunteer;
import foodrescue.service.DistributionService;

import java.time.LocalDateTime;

/**
 * Abstraksi penyimpanan data (Repository Pattern) untuk Smart Food Rescue & Distribution System.
 */
public interface DataRepository {

    boolean isDatabaseConnected();

    String getStorageMode();

    String getStatusMessage();

    DistributionService loadOrSeed(LocalDateTime defaultNow);

    void saveUser(User user);

    void saveDonation(Donation donation);

    void updateFoodItem(FoodItem item);

    void saveRequest(DistributionRequest request);

    void updateRequest(DistributionRequest request);

    void saveDistribution(Distribution dist);

    void updateDistribution(Distribution dist);

    void updateVolunteer(Volunteer volunteer);

    void saveRejectedRecord(RejectedFoodRecord record);

    void saveAppState(DistributionService service);

    DistributionService resetToDemo(LocalDateTime defaultNow);
}
