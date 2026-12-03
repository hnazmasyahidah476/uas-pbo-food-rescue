package com.foodrescue.repository;

import com.foodrescue.model.Distribution;
import com.foodrescue.model.DistributionRequest;
import com.foodrescue.model.Donation;
import com.foodrescue.model.User;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Wadah seluruh data aplikasi (Collection) yang disimpan ke satu file. */
public class DataStore implements Serializable {
    private List<User> users = new ArrayList<>();
    private List<Donation> donations = new ArrayList<>();
    private List<DistributionRequest> requests = new ArrayList<>();
    private List<Distribution> distributions = new ArrayList<>();

    public List<User> getUsers() { return users; }
    public List<Donation> getDonations() { return donations; }
    public List<DistributionRequest> getRequests() { return requests; }
    public List<Distribution> getDistributions() { return distributions; }
}
