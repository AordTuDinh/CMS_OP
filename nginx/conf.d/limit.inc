geo $limit {
    default         1;
    127.0.0.1       0;
    ::1             0;
    10.0.0.0/8      0;
    192.168.0.0/16  0;
    103.9.206.0/24  0;
}

map $limit $limit_key {
    1   "a";
    0   "";
}

limit_req_zone $limit_key zone=my_limit_1:20m rate=100r/s;
