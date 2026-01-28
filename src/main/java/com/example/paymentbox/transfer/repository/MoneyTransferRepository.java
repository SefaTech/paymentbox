package com.example.paymentbox.transfer.repository;

import com.example.paymentbox.transfer.domain.MoneyTransfer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MoneyTransferRepository extends JpaRepository<MoneyTransfer, Long> {

    List<MoneyTransfer> findByFromUserIdOrToUserIdOrderByCreatedAtDesc(String fromUserId, String toUserId);
}

