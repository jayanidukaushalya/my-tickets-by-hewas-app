package com.jayanidukaushalya.myticketsbyhewas.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface TicketDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertAll(List<TicketEntity> tickets);

    @Query("SELECT * FROM tickets WHERE userId = :userId ORDER BY purchaseDate DESC")
    List<TicketEntity> getTicketsForUser(String userId);

    @Query("SELECT * FROM tickets WHERE id = :ticketId LIMIT 1")
    TicketEntity getTicketById(String ticketId);

    @Query("SELECT COUNT(*) FROM tickets")
    int countTickets();

    @Query("DELETE FROM tickets WHERE userId = :userId")
    void deleteTicketsForUser(String userId);

    @Query("UPDATE tickets SET status = :status WHERE id = :ticketId")
    void updateStatus(String ticketId, String status);
}
