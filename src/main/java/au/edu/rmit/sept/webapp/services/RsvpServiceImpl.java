package au.edu.rmit.sept.webapp.services;

import au.edu.rmit.sept.webapp.models.Event;
import au.edu.rmit.sept.webapp.models.Rsvp;
import au.edu.rmit.sept.webapp.repositories.RsvpRepository;
import au.edu.rmit.sept.webapp.utils.QrCodeGenerator;
import com.google.zxing.WriterException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

@Service
public class RsvpServiceImpl implements RsvpService {

    private final RsvpRepository rsvpRepository;

    @Autowired
    public RsvpServiceImpl(RsvpRepository rsvpRepository) {
        this.rsvpRepository = rsvpRepository;
    }

    @Override
    public List<Rsvp> getAll() {
        return rsvpRepository.findAll();
    }

    @Override
    public List<Rsvp> getRsvpsByEventId(Long id) {
        return rsvpRepository.findByEventId(id);
    }

    @Override
    public Rsvp saveRsvp(Rsvp rsvp) {
        Rsvp savedRsvp = rsvpRepository.saveRsvp(rsvp);
        try {
            String qrCodeText = "/rsvp/" + savedRsvp.getRsvpId() + "/check-in";
            byte[] qrCodeImage = QrCodeGenerator.generateQRCodeImage(qrCodeText, 250, 250);
            savedRsvp.setQrCode(qrCodeImage);
            rsvpRepository.updateRsvp(savedRsvp);
        } catch (WriterException | IOException e) {
            e.printStackTrace();
        }
        return savedRsvp;
    }

    @Override
    public List<Rsvp> getByFilters(String q, String status) {
        return rsvpRepository.findByFilters(q, status);
    }

    @Override

    public boolean hasUserRsvped(Long eventId, String email) {
        return rsvpRepository.existsRsvp(eventId, email);
    }

    @Override
    public void cancelRsvp(Long eventId, String email) {
        rsvpRepository.deleteRsvp(eventId, email);
    }

    @Override
    public Rsvp getRsvpByEventAndEmail(Long eventId, String email) {
        return rsvpRepository.findByEventAndEmail(eventId, email);
    }

    @Override
    public Rsvp updateRsvp(Rsvp rsvp) {
        return rsvpRepository.updateRsvp(rsvp);
    }

    @Override
    public List<Rsvp> findByEventId(Long eventId) {
        return rsvpRepository.findByEventId(eventId);
    }

    @Override
    public List<Event> getRsvpsForUser(String email) {
        return rsvpRepository.findByUserEmail(email);
    }

    @Override
    public List<Rsvp> getByOrganiser(String organiserUsername) {
        return rsvpRepository.findByOrganiser(organiserUsername);
    }

    @Override
    public List<Rsvp> getByOrganiserAndFilters(String organiserUsername, String q, String status) {
        return rsvpRepository.findByOrganiserAndFilters(organiserUsername, q, status);
    }

    @Override
    public List<Rsvp> getByOrganiserAndEventIdAndFilters(String organiserUsername, Long eventId, String q, String status) {
        return rsvpRepository.findByOrganiserAndEventIdAndFilters(organiserUsername, eventId, q, status);
    }

    @Override
    public void checkInRsvp(Long rsvpId) {
        Rsvp rsvp = rsvpRepository.findById(rsvpId);
        if (rsvp != null) {
            rsvp.setAttended(true);
            rsvpRepository.updateRsvp(rsvp);
        }
    }

    @Override
    public Rsvp getRsvpById(Long rsvpId) {
        return rsvpRepository.findById(rsvpId);
    }
}
