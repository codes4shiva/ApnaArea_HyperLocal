package com.apnaarea.repository;

import com.apnaarea.domain.Pincode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PincodeRepository extends JpaRepository<Pincode, String> {
    List<Pincode> findByDistrict(String district);
    List<Pincode> findByState(String state);
    boolean existsByPincode(String pincode);
}
