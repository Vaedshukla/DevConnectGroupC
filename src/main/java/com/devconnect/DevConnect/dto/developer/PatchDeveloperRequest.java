package com.devconnect.DevConnect.dto.developer;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.util.List;

/**
 * Partial-update (PATCH) request contract for Developer.
 * Omitted or explicitly null fields leave existing stored values unchanged.
 * Non-null fields overwrite only those properties (passing "" on optional text
 * fields clears them; passing a non-null skills list replaces the skills set).
 */
public class PatchDeveloperRequest {

    private String name;
    private String email;
    private String phoneNumber;
    private String bio;
    private String city;
    private Double yearsOfExperience;

    @JsonAlias("githubInURL")
    private String githubUrl;

    @JsonAlias("linkedInURL")
    private String linkedInUrl;

    private List<String> skills;

    public PatchDeveloperRequest() {}

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
    }

    public String getLinkedInUrl() {
        return linkedInUrl;
    }

    public void setLinkedInUrl(String linkedInUrl) {
        this.linkedInUrl = linkedInUrl;
    }

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
    }
}
