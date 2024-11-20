#! /usr/bin/env python

import argparse
from util import *

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description='Specify the arguments.')
    parser.add_argument('--metadbs', type=str, help="meta addresses", required=True)
    parser.add_argument('--cluster_name', type=str, help="cluster name", required=True)
    parser.add_argument('--dump_tables', type=str, help="tables to dump", required=True)
    parser.add_argument('--mysql_host', type=str, help="mysql host/ip", default="127.0.0.1")
    parser.add_argument('--mysql_port', type=int, help="mysql port", default=3306)
    parser.add_argument('--mysql_user', type=str, help="mysql user", default="cdcuser")
    parser.add_argument('--mysql_pass', type=str, help="mysql password", default="cdcpasswd")
    parser.add_argument('--mysql_db', type=str, help="mysql database name", default="cdcdb")
