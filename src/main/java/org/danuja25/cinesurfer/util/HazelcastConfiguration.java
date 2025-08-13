//package org.danuja25.cinesurfer.util;
//
//import com.hazelcast.config.Config;
//import com.hazelcast.config.MapConfig;
//import com.hazelcast.core.Hazelcast;
//import com.hazelcast.core.HazelcastInstance;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//@Configuration
//public class HazelcastConfiguration {
//
//    @Bean
//    public HazelcastInstance hazelcastInstance() {
//        Config config = new Config();
//        config.setInstanceName("hazelcast-instance")
//              .addMapConfig(
//                      new MapConfig()
//                              .setName("flixes")
//                              .setTimeToLiveSeconds(20));
//        return Hazelcast.newHazelcastInstance(config);
//    }
//}