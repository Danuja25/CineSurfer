package org.danuja25.cinesurfer.dataaccess.model.watchlist;

import jakarta.persistence.*;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;

@NamedEntityGraphs({
        @NamedEntityGraph(
                name = "watchList.flixAndCastWithoutPhoto",
                attributeNodes = {
                        @NamedAttributeNode(value = "flix", subgraph = "flixWithCastNoPhoto")
                },
                subgraphs = {
                        @NamedSubgraph(name = "flixWithCastNoPhoto", attributeNodes = {
                                @NamedAttributeNode("cast"),
                                @NamedAttributeNode("poster"),
                                @NamedAttributeNode("tags")
                        })
                }
        ),
        @NamedEntityGraph(
                name = "watchList.flixOnly",
                attributeNodes = {
                        @NamedAttributeNode(value = "flix", subgraph = "flixBasic")
                },
                subgraphs = {
                        @NamedSubgraph(name = "flixBasic", attributeNodes = {
                                @NamedAttributeNode("poster")
                        })
                }
        )
})
@Entity
@Table(name = "watch_list")
public class WatchListEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    @OneToOne
    private FlixEntity flix;

    private long watchOrder;

    public void setId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public FlixEntity getFlix() {
        return flix;
    }

    public void setFlix(FlixEntity flix) {
        this.flix = flix;
    }

    public long getWatchOrder() {
        return watchOrder;
    }

    public void setWatchOrder(long order) {
        this.watchOrder = order;
    }
}
