#! /usr/bin/env python

import sys
import argparse
import re

from util import *

# check the state of the cdc job first:
# if the error_code is not 0 and error_info is not Ok, keep retrying.
# if both dump_state and dispatch_state is running, start from stop_dump_job
# if dump_state is 'stop by manual', and dispatch state is running, start from getting GTIDs and cdcStopGtidsPos
# if dump_state is running and dispatch state is 'stop by manual', first startDispatchWrite, then sleep, and then start from stop_dump_job.
# the case of dump_state=='stop by manual' and dispatch_sate=='stop by manual' does not exist?

def checkProcess(job_params, params1, params2, src, dest, debug=False):
    if debug:
        print("from %s to %s" % (src, dest))
        print("job_params:\n%s" % str(job_params))
        print("mysql_params:\n%s" % str(mysql_params))
        print("klustron_params:\n%s" % str(klustron_params))
    dump_stop_str = 'stop by manual'
    dispatch_stop_str = 'stop by manual'
    worker = getCDCPrimary(job_params['cdc'], debug)
    if worker is None:
        print("No primary for cdc nodes, quit")
        return False
    r = cdcGetJobState(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], debug)
    if r is None or r['error_code'] != '0':
        print('cdcGetJobState error!')
        return False
    dump_st0 = r['stateobj']['dump_state']
    dispatch_st0 = r['stateobj']['dispatch_state']
    # make it run if dispatch write is stopped.
    if dispatch_st0 == dispatch_stop_str:
        ret = cdcStartDispatchWrite(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'],  debug)
        if debug:
            print("start dispatch write at %s : %s" % (str(time.ctime()), str(ret)))
        time.sleep(20)
    # stop dump if it is running
    if dump_st0 != dump_stop_str:
        ret = cdcStopDumpJob(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], debug)
        if debug:
            print("stop dump job at %s : %s" % (str(time.ctime()), str(ret)))
    # always stop 20 for seconds, during debug mode.
    if debug:
        time.sleep(20)
    waitForStopDump(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], debug)
    if debug:
        sec=50
        print("sleep %d seconds: " % sec)
        i=0
        while i < sec:
            time.sleep(1)
            i+=1
            print(i, end=' ', flush=True)
        print("")
    params = params1
    conn1 = getMySQLConn(params['host'], params['port'], params['user'],
            params['password'], params['db'])
    if conn1 is None:
        print('can not connect to source database')
        return False
    csr1 = conn1.cursor()
    if src == 'mysql':
        gtid = getMySQLGTID(csr1)
        if gtid is None:
            print('can not get source gtid')
            return False
        gtidpos = "-1@%s" % gtid
    else:
        gtids = getKlustronGTIDs(csr1)
        if gtids is None:
            print('can not get source gtids')
            return False
        strs = []
        for idp in gtids:
            strs.append("@".join(idp))
        gtidpos = ";".join(strs)
    if debug:
        print("gtidpos:"+gtidpos)
    ret = cdcStopGtidsPos(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'],  gtidpos, debug)
    if debug:
        print("set stop gtids pos at %s : %s" % (str(time.ctime()), str(ret)))
    waitForGTIDPos(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], debug)
    params = params2
    conn2 = getMySQLConn(params['host'], params['port'], params['user'],
            params['password'], params['db'])
    if conn2 is None:
        print('can not connect to dest database')
        return False
    csr2 = conn2.cursor()
    if src == 'mysql':
        csr2.execute("set transaction_isolation='repeatable read'")
        csr2.execute('start transaction with snapshot')
    else:
        csr2.execute("set transaction_isolation='REPEATABLE-READ'")
        csr2.execute('start transaction with consistent snapshot')
    ret = cdcStartDispatchWrite(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'],  debug)
    if debug:
        print("start dispatch write at %s : %s" % (str(time.ctime()), str(ret)))
    tbs=getTableNamesCursor(csr1)
    if tbs is None:
        print('can not get table list')
        return False
    for tb in tbs:
        if tb == 'kunlun_cdc_dump_state':
            continue
        reobj = re.match(job_params['dump_tables'], '%s.%s' % (mysql_params['db'], tb))
        if reobj is not None:
            print('checking table %s' % tb)
            cols = getColNamesCursor(csr1,  tb)
            if cols is None:
                print('can not get column list')
                return False
            colist=",".join(cols)
            ret = compareTableCursor(csr1, csr2, tb, colist)
            #ret = compareTableCursorUsingDiff(csr1, csr2, tb, colist)
            if ret:
                print('finish checking table %s' % tb)
            else:
                print('fail to check table %s' % tb)
    csr2.close()
    csr1.close()
    conn2.close()
    conn1.close()

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description='Specify the arguments.')
    parser.add_argument('--cdc', type=str, help="cdc addresses", default="192.168.0.136:18002")
    parser.add_argument('--metadbs', type=str, help="meta addresses", default="192.168.0.16:3306")
    parser.add_argument('--job_name', type=str, help="job name", default="mysql")
    parser.add_argument('--dump_tables', type=str, help="tables to dump", default="cdcdb.*")
    #parser.add_argument('--cdc', type=str, help="cdc addresses", required=True)
    #parser.add_argument('--metadbs', type=str, help="meta addresses", required=True)
    #parser.add_argument('--job_name', type=str, help="job name", required=True)
    #parser.add_argument('--dump_tables', type=str, help="tables to dump", required=True)
    parser.add_argument('--mysql_host', type=str, help="mysql host/ip", default="192.168.0.16")
    parser.add_argument('--mysql_port', type=int, help="mysql port", default=3306)
    parser.add_argument('--mysql_user', type=str, help="mysql user", default="cdcuser")
    parser.add_argument('--mysql_pass', type=str, help="mysql password", default="cdcpasswd")
    parser.add_argument('--mysql_db', type=str, help="mysql database name", default="cdcdb")
    parser.add_argument('--klustron_host', type=str, help="klustron computing node host/ip", default="192.168.0.110")
    parser.add_argument('--klustron_port', type=int, help="klustron computing node port(MySQL protocol)", default=47002)
    parser.add_argument('--klustron_user', type=str, help="klustron computing node user", default="abc")
    parser.add_argument('--klustron_pass', type=str, help="klustron computing node password", default="abc")
    parser.add_argument('--klustron_db', type=str, help="klustron database name", default="cdcdb")
    parser.add_argument('--src', type=str, help="source", default="mysql")
    parser.add_argument('--dest', type=str, help="destination", default="klustron")
    parser.add_argument('--debug', help="whether to turn on debug", default=False, action='store_true')
    args = parser.parse_args()
    job_params = {
            "cdc": args.cdc,
            "metadbs": args.metadbs,
            "job_name": args.job_name,
            "dump_tables": args.dump_tables
            }
    mysql_params = {
            "host": args.mysql_host,
            "port": args.mysql_port,
            "user": args.mysql_user,
            "password": args.mysql_pass,
            "db": args.mysql_db
            }
    klustron_params = {
            "host": args.klustron_host,
            "port": args.klustron_port,
            "user": args.klustron_user,
            "password": args.klustron_pass,
            "db": args.klustron_db
            }
    if args.src == "mysql" and args.dest == "klustron":
        checkProcess(job_params, mysql_params, klustron_params, args.src, args.dest, args.debug)
    elif args.src == 'klustron' and args.dest == 'mysql':
        checkProcess(job_params, klustron_params, mysql_params, args.src, args.dest, args.debug)
    else:
        print("bad direction from %s to %s" % (args.src, args.dest))
        sys.exit(1)
