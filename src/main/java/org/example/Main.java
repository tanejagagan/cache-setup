package org.example;

import org.duckdb.DuckDBConnection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;


public class Main {
    public static void main(String[] args) throws SQLException {

        var properties = new Properties();
        DuckDBConnection connection = (DuckDBConnection) DriverManager.getConnection("jdbc:duckdb:", properties);
        var awsKey = System.getenv("AWS_ACCESS_KEY_ID");
        var awsSecretKey = System.getenv("AWS_SECRET_ACCESS_KEY");
        var awsRegion = "us-west-1";
        var parquetFileLocation = System.getenv("TEST_FILE_LOCATION");
        String[] statements = {"""
    CREATE OR REPLACE SECRET secret (
            TYPE s3,
            PROVIDER config,
            KEY_ID '%s',
            SECRET '%s',
            REGION '%s'
        )""".formatted(awsKey, awsSecretKey, awsRegion),
                "SET disable_parquet_prefetching = true",
                "SET enable_external_file_cache = false",
                "SET arrow_large_buffer_size = true",
                "INSTALL cache_httpfs FROM community",
                "LOAD cache_httpfs",
                "SET cache_httpfs_cache_directory='/tmp/my_cache/'",
                "SET cache_httpfs_cache_block_size=2097152",
        };

        for (String sql : statements) {
            try (var statement = connection.createStatement()) {
                statement.execute(sql);
            }
        }

        // This should create cache files in /tmp/my_cache location with 2 mb
        try (var statement = connection.createStatement()) {
            statement.execute("select * from read_parquet('%s')".formatted(parquetFileLocation));
        }


        // New Connection
        var newConnection = connection.duplicate();

        // This should create cache files in /tmp/duckdb_cache_httpfs_cache location with default size
        try (var statement = newConnection.createStatement()) {
            statement.execute("select * from read_parquet('%s')".formatted(parquetFileLocation));
        }
    }
}