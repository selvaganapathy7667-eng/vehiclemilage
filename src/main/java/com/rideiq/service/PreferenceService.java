package com.rideiq.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rideiq.dao.UserPreferenceDao;
import com.rideiq.dao.VehicleDao;
import com.rideiq.dto.AuthDTOs;
import com.rideiq.exception.BadRequestException;
import com.rideiq.model.UserPreference;

@Service
public class PreferenceService {

    private final UserPreferenceDao preferenceDao;
    private final VehicleDao vehicleDao;

    public PreferenceService(UserPreferenceDao preferenceDao, VehicleDao vehicleDao) {
        this.preferenceDao = preferenceDao;
        this.vehicleDao = vehicleDao;
    }

    public UserPreference getPreferences(Long userId) {
        return preferenceDao.getOrCreateDefault(userId);
    }

    @Transactional
    public UserPreference updatePreferences(Long userId, AuthDTOs.PreferenceRequest req) {
        UserPreference pref = preferenceDao.getOrCreateDefault(userId);
        if (req.getDefaultVehicleId() != null) {
            vehicleDao.findByIdAndUserId(req.getDefaultVehicleId(), userId)
                    .orElseThrow(() -> new BadRequestException("Selected default vehicle does not exist."));
        }
        String accent = "RED".equalsIgnoreCase(req.getAccentColor()) ? "RED" : "BLUE";
        String dateFormat = switch (req.getDateFormat() != null ? req.getDateFormat() : "dd-MM-yyyy") {
            case "yyyy-MM-dd", "MM/dd/yyyy", "dd/MM/yyyy" -> req.getDateFormat();
            default -> "dd-MM-yyyy";
        };
        if (req.getMileageDropSignificantPct().compareTo(req.getMileageDropModeratePct()) <= 0) {
            throw new BadRequestException("Significant mileage drop threshold must be higher than moderate threshold.");
        }

        pref.setAnimationEnabled(req.isAnimationEnabled());
        pref.setNeonEnabled(req.isNeonEnabled());
        pref.setAccentColor(accent);
        pref.setDateFormat(dateFormat);
        pref.setDefaultVehicleId(req.getDefaultVehicleId());
        pref.setNotificationEnabled(req.isNotificationEnabled());
        pref.setBrowserNotificationsEnabled(req.isBrowserNotificationsEnabled());
        pref.setMileageDropModeratePct(req.getMileageDropModeratePct());
        pref.setMileageDropSignificantPct(req.getMileageDropSignificantPct());
        pref.setReserveFuelDefault(req.getReserveFuelDefault());

        preferenceDao.update(pref);
        return preferenceDao.getOrCreateDefault(userId);
    }
}
