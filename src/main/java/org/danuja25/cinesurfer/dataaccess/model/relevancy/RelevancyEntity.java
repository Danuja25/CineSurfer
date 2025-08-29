
package org.danuja25.cinesurfer.dataaccess.model.relevancy;

import jakarta.persistence.*;
import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;

@Entity
@Table(name = "relevancy")
public class RelevancyEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "first_id")
    private FlixEntity first;

    @ManyToOne
    @JoinColumn(name = "second_id")
    private FlixEntity second;

    private double score;

    public RelevancyEntity() {
    }

    public FlixEntity getSecond() {
        return second;
    }

    public void setSecond(FlixEntity second) {
        this.second = second;
    }

    public FlixEntity getFirst() {
        return first;
    }

    public void setFirst(FlixEntity first) {
        this.first = first;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        this.score = score;
    }
}
