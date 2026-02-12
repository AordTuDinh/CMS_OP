package net.k2.controller.bean;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.k2.Status;
import org.slf4j.Logger;

import java.util.concurrent.atomic.AtomicLong;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Message {

    private static final AtomicLong counter = new AtomicLong();

    private long id;
    private int status;
    private String desc;
    private String endAt;
    private String link;

    public static Message build(Logger log, Status status, String desc) {
        Message message = Message.builder()
                .id(counter.incrementAndGet())
                .status(status.getValue())
                .desc(desc)
                .build();
        String s = String.valueOf(message);
        switch (status) {
            case SUCCESS:
                log.info(s);
                break;
            case NO_MAIL:
                log.debug(s);
                break;
            default:
                log.error(s);
        }
        return message;
    }

    public static Message build(Logger log, Status status, String desc, String endAt, String link) {
        Message message = Message.builder()
                .id(counter.incrementAndGet())
                .status(status.getValue())
                .desc(desc)
                .endAt(endAt)
                .link(link)
                .build();
        log.error(String.valueOf(message));
        return message;
    }
}
