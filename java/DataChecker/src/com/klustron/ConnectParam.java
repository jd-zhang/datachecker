package com.klustron;

import net.sourceforge.argparse4j.inf.ArgumentParser;
import net.sourceforge.argparse4j.inf.Namespace;

public class ConnectParam {
    private String host;
    private int port;
    private String user;
    private String password;
    private String db;

    public ConnectParam(String host,
            int port,
            String user,
            String password,
            String dbname) {
        super();
        this.host = host;
        this.port = port;
        this.user = user;
        this.password = password;
        this.db = dbname;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getUser() {
        return user;
    }

    public String getPassword() {
        return password;
    }

    public String getDb() {
        return db;
    }

    public static void setArgumentParser(ArgumentParser parser, String type,
                                         String host, int port, String user,
                                         String pass, String dbname) {
        if (type.equalsIgnoreCase("src")) {
            parser.addArgument("--src_host").help("source host/ip").setDefault(host);
            parser.addArgument("--src_port").help("source port")
                .type(Integer.class).setDefault(port);
            parser.addArgument("--src_user").help("source user").setDefault(user);
            parser.addArgument("--src_pass").help("source password").setDefault(pass);
            parser.addArgument("--src_db").help("source database name").setDefault(dbname);
        } else if (type.equalsIgnoreCase("dest")) {
            parser.addArgument("--dest_host").help("destination host/ip").setDefault(host);
            parser.addArgument("--dest_port").help("destination port")
                .type(Integer.class).setDefault(port);
            parser.addArgument("--dest_user").help("destination user").setDefault(user);
            parser.addArgument("--dest_pass").help("destination password").setDefault(pass);
            parser.addArgument("--dest_db").help("klustron database name").setDefault(dbname);
        } else if (type.equalsIgnoreCase("")) {
            parser.addArgument("--host").help("host/ip").setDefault(host);
            parser.addArgument("--port").help("port")
                .type(Integer.class).setDefault(port);
            parser.addArgument("--user").help("user").setDefault(user);
            parser.addArgument("--pass").help("password").setDefault(pass);
            parser.addArgument("--db").help("database name").setDefault(dbname);
        }
    }

    public static ConnectParam fromNamespace(Namespace argmap, String type) {
        if (type.equalsIgnoreCase("src")) {
            return new ConnectParam(
                                    argmap.getString("src_host"), argmap.getInt("src_port"),
                                    argmap.getString("src_user"), argmap.getString("src_pass"),
                                    argmap.getString("src_db"));
        } else if (type.equalsIgnoreCase("dest")) {
            return new ConnectParam(
                                    argmap.getString("dest_host"), argmap.getInt("dest_port"),
                                    argmap.getString("dest_user"), argmap.getString("dest_pass"),
                                    argmap.getString("dest_db")
                    );
        } else if (type.equalsIgnoreCase("")) {
            return new ConnectParam(
                                    argmap.getString("host"), argmap.getInt("port"),
                                    argmap.getString("user"), argmap.getString("pass"),
                                    argmap.getString("db")
                    );
        }else {
            return null;
        }
    }

}
