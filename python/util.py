#/usr/bin/env python

import requests
import time
import json
import mysql.connector
import mysql.connector.constants
import os
import time
import inspect
import asyncio
import threading

def getTime():
    return int(time.time())

def get_mysql_conn_params(host, port, user, password, dbname):
    mysql_conn_params = {}
    mysql_conn_params['host'] = host
    mysql_conn_params['port'] = port
    mysql_conn_params['user'] = user
    mysql_conn_params['password'] = password
    mysql_conn_params['database'] = dbname
    mysql_conn_params['use_pure'] = True
    if 'ssl_disabled' in mysql.connector.constants.DEFAULT_CONFIGURATION:
        mysql_conn_params['ssl_disabled'] = True
    return mysql_conn_params

def getString(val):
    if type(val) is not str:
        return val.decode()
    else:
        return val

# return None on database error
def getMySQLConn(host, port, user, password, dbname):
    mysql_conn_params = get_mysql_conn_params(host, port, user, password, dbname)
    conn = None
    try:
        conn = mysql.connector.connect(**mysql_conn_params)
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        pass
    return conn

def clearCursorRecs(cur):
    fetchCount = 50000
    try:
        while True:
            unused = cur.fetchmany(fetchCount)
            if unused is None or len(unused) == 0:
                break
    except mysql.connector.errors.Error as err:
        pass

def closeCursor(cur):
    if cur is None:
        return
    try:
        cur.close()
    except mysql.connector.errors.Error as err:
        pass

def closeConnection(conn):
    if conn is None:
        return
    try:
        conn.close()
    except mysql.connector.errors.Error as err:
        pass

async def clearCursorRecsAsync(cur):
    fetchCount = 50000
    try:
        while True:
            unused = cur.fetchmany(fetchCount)
            if unused is None or len(unused) == 0:
                break
    except mysql.connector.errors.Error as err:
        pass

def getClusterMetaSummary(conn):
    try:
        csr = conn.cursor()
        csr.execute('select cluster_id, cluster_name from pg_cluster_meta')
        mrow = csr.fetchone()
        csr.close()
        return {'cluster_id':mrow[0], 'cluster_name':mrow[1]}
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        return None

def getClusterMetaNodes(conn):
    try:
        nodes = []
        csr = conn.cursor()
        csr.execute('select hostaddr, port, user_name, passwd from pg_cluster_meta_nodes where is_master=1')
        rows = csr.fetchall()
        for mrow in rows:
            nodes.append({'hostaddr':mrow[0], 'port':mrow[1], 'user_name':mrow[2], 'passwd':mrow[3]})
        csr.close()
        return nodes
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        return None

def getClusterShardNodes(conn):
    try:
        nodes = []
        csr = conn.cursor()
        csr.execute('select hostaddr, port, user_name, passwd, shard_id from pg_shard_node')
        rows = csr.fetchall()
        for row in rows:
            nodes.append({'hostaddr':row[0], 'port':row[1], 'user_name':row[2], 'passwd':row[3], 'shard_id':row[4]})
        csr.close()
        return nodes
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        return None

# here do not close cursor
# return None on database error
def getColNamesCursor(csr1, table_name):
    try:
        csr1.execute("select * from %s limit 1" % table_name) 
        csr1.fetchall()
        cols = csr1.column_names
        return cols
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        return None

# return None on database error
# return [] if there is/are no primary key(s)
# otherwise, return list of primary key columns
def getMySQLPrimaryKeysCursor(csr1, table_name):
    try:
        csr1.execute("show keys from %s where key_name='PRIMARY'" % table_name) 
        rows = csr1.fetchall()
        cols = []
        for row in rows:
            cols.append(row[4])
        return cols
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        return None

# return None on database error
# return [] if there is/are no unique key(s)
# otherwise, return list of unique key columns
def getMySQLUniqueKeysCursor(csr1, table_name):
    try:
        csr1.execute("show keys from %s where non_unique=0" % table_name) 
        rows = csr1.fetchall()
        cols = []
        for row in rows:
            cols.append(row[4])
        return cols
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        return None

def getColNames(conn1, table_name):
    try:
        csr1 = conn1.cursor()
        ret = getColNamesCursor(csr1, table_name)
        csr1.close()
        return ret
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        return None

# do not close cursor here.
# return None on database Error.
def getTableNamesCursor(csr1):
    try:
        csr1.execute("show tables")
        rows = csr1.fetchall()
        names=[]
        for row in rows:
            val = getString(row[0])
            names.append(val)
        return names
    except mysql.connector.errors.Error as err:
        return None

# return None on database error.
def getTableNames(conn1):
    try:
        csr1 = conn1.cursor()
        ret = getTableNamesCursor(csr1)
        csr1.close()
        return ret
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        return None

# Here we just use cursor, but not close it.
# Return True if dump to file, False if fail or database error.
def dumpTableToFileCursor(csr, table_name, colist, outfile, debug=False, orderby=None):
    fetchCount = 10000
    try:
        outf = open(outfile, 'w')
        if orderby is None:
            orderby = colist
        query = "select %s from %s order by %s" % (colist, table_name, orderby)
        if debug:
            print("query:" + query)
        csr.execute(query)
        while True:
            rows = csr.fetchmany(size=fetchCount)
            if rows is None or len(rows) == 0:
                break
            for row in rows:
                print('[%s]->%s' % (colist, row), file=outf)
        outf.close()
        return True
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        pass
    except OSError as oserr:
        # TODO: print/show the error
        pass
    return False

# Return true if dump to file, False if fail or database error.
def dumpTableToFile(conn, table_name, colist, outfile, debug=False, orderby=None):
    try:
        csr = conn.cursor()
        ret = dumpTableToFileCursor(csr, table_name, colist, outfile, debug, orderby)
        csr.close()
        return ret
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        pass
    return False

# here we just use cursors, but not close them.
# Return True if compared, and False if there is error during dumping
def compareTableCursorUsingDiff(csr1, csr2, table_name, colist, debug=False, orderby=None):
    fname1 = "__records1"
    fname2 = "__records2"
    ret1 = dumpTableToFileCursor(csr1, table_name, colist, fname1, debug, orderby)
    ret2 = dumpTableToFileCursor(csr2, table_name, colist, fname2, debug, orderby)
    if ret1 and ret2:
        ret = os.system("diff %s %s" % (fname1, fname2))
        if ret == 0:
            print("records are same!")
        return True
    return False

async def getRowsAsync(csr, fetchCount):
    t1 = time.time()
    retrows = tuple(csr.fetchmany(size=fetchCount))
    t2 = time.time()
    return retrows, t2 - t1

# This does not help, so do not use it now.
async def getRowsAsyncWrapper(src, fetchCount):
    return await getRows(src, fetchCount)

async def getRowsPairAsync(csr1, csr2, fetchCount):
    rowspair = await asyncio.gather(getRowsAsync(csr1, fetchCount), getRowsAsync(csr2, fetchCount))
    return rowspair

async def clearTwoCursorsAsync(csr1, csr2):
    res = await asyncio.gather(clearCursorRecsAsync(csr1), clearCursorRecsAsync(csr2))
    return res

# Return True if compare successfully, and False if not compared.
def compareTableCursorAsync(csr1, csr2, table_name, colist, debug=False, orderby=None):
    fetchCount = 50000
    showTime = True
    showProcess = True
    try:
        countquery = "select count(1) from %s" % table_name
        csr1.execute(countquery)
        csr2.execute(countquery)
        rows1 = csr1.fetchall()[0][0]
        rows2 = csr2.fetchall()[0][0]
        print("[%s] Checking table %s, records in source:%d, records in target:%d" % (time.ctime(), table_name, rows1, rows2))
        if orderby is None:
            orderby = colist
        query = "select %s from %s order by %s" % (colist, table_name, orderby)
        if debug:
            print("(table:%s) query:%s" % (table_name, query))
        csr1.execute(query)
        csr2.execute(query)
        foundDiff = False
        done1 = False
        done2 = False
        fetchtime = 0
        ftime1 = 0
        ftime2 = 0
        comptime = 0
        #k = 1
        while True:
            t1 = time.time()
            loop = asyncio.get_event_loop()
            rowspair = loop.run_until_complete(getRowsPairAsync(csr1, csr2,fetchCount))
            rows1 = rowspair[0][0]
            rows2 = rowspair[1][0]
            t2 = time.time()
            #if showProcess:
            #    print(k, end=' ', flush=True)
            #    if k % 50 == 0:
            #        print("")
            #k = k + 1
            fetchtime += t2 - t1
            ftime1 += rowspair[0][1]
            ftime2 += rowspair[1][1]
            chksz = len(rows1)
            if len(rows2) < chksz:
                chksz = len(rows2)
            i = 0
            while i < chksz:
                rec1 = rows1[i]
                rec2 = rows2[i]
                if rec1 != rec2:
                    print("[%s] (table:%s) the record in source is %s, but the record in target is %s" % (time.ctime(), table_name, str(rec1), str(rec2)))
                    foundDiff = True
                    break
                i = i + 1
            if not foundDiff:
                if i < len(rows1):
                    rec1 = rows1[i]
                    print("[%s] (table:%s) source has record %s, but target does not have it !" % (time.ctime(), table_name, str(rec1)))
                    foundDiff = True
                elif i < len(rows2):
                    rec2 = rows2[i]
                    print("[%s] (table:%s) target has record %s, but source does not have it !" % (time.ctime(), table_name, str(rec2)))
                    foundDiff = True
            if len(rows1) < fetchCount:
                done1 = True
            if len(rows2) < fetchCount:
                done2 = True
            t3 = time.time()
            comptime += t3 - t2
            if foundDiff or done1 or done2:
                break
        #t1 = time.time()
        #loop = asyncio.get_event_loop()
        #loop.run_until_complete(clearTwoCursorsAsync(csr1, csr2))
        #t2 = time.time()
        if not foundDiff:
            print("[%s] (table:%s) records are same" % (time.ctime(), table_name))
        if showTime and debug:
            print("(table:%s) fetch time: %s" % (table_name,str(fetchtime)))
            print("(table:%s) fetch time 1: %s" % (table_name,str(ftime1)))
            print("(table:%s) fetch time 2: %s" % (table_name,str(ftime2)))
            print("(table:%s) comp time: %s" % (table_name,str(comptime)))
            #print("(table:%s) clear time: %s" % (table_name,str(t2 - t1)))
        return True
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        # print(str(err))
        pass
    return False

class FetchThread(threading.Thread):
    def __init__(self, cur, fetchCount, retlist):
        threading.Thread.__init__(self)
        self.cur = cur
        self.fetchCount = fetchCount
        self.retlist = retlist
    def run(self):
        t1 = time.time()
        rows = self.cur.fetchmany(size=self.fetchCount)
        t2 = time.time()
        self.retlist.append(rows)
        self.retlist.append(t2-t1)

# Return True if compare successfully, and False if not compared.
def compareTableCursorMT(csr1, csr2, table_name, colist, debug=False, orderby=None):
    fetchCount = 50000
    showTime = True
    showProcess = True
    try:
        countquery = "select count(1) from %s" % table_name
        csr1.execute(countquery)
        csr2.execute(countquery)
        rows1 = csr1.fetchall()[0][0]
        rows2 = csr2.fetchall()[0][0]
        print("[%s] Checking table %s, records in source:%d, records in target:%d" % (time.ctime(), table_name, rows1, rows2))
        if orderby is None:
            orderby = colist
        query = "select %s from %s order by %s" % (colist, table_name, orderby)
        if debug:
            print("(table:%s) query:%s" % (table_name, query))
        csr1.execute(query)
        csr2.execute(query)
        foundDiff = False
        done1 = False
        done2 = False
        fetchtime = 0
        ftime1 = 0
        ftime2 = 0
        comptime = 0
        #k = 1
        while True:
            t1 = time.time()
            result1 = []
            result2 = []
            thr1 = FetchThread(csr1, fetchCount, result1)
            thr2 = FetchThread(csr2, fetchCount, result2)
            thr1.start()
            thr2.start()
            thr1.join()
            thr2.join()
            rows1 = result1[0]
            rows2 = result2[0]
            t2 = time.time()
            #if showProcess:
            #    print(k, end=' ', flush=True)
            #    if k % 50 == 0:
            #        print("")
            #k = k + 1
            fetchtime += t2 - t1
            ftime1 += result1[1]
            ftime2 += result2[1]
            chksz = len(rows1)
            if len(rows2) < chksz:
                chksz = len(rows2)
            i = 0
            while i < chksz:
                rec1 = rows1[i]
                rec2 = rows2[i]
                if rec1 != rec2:
                    print("[%s] (table:%s) the record in source is %s, but the record in target is %s" % (time.ctime(), table_name, str(rec1), str(rec2)))
                    foundDiff = True
                    break
                i = i + 1
            if not foundDiff:
                if i < len(rows1):
                    rec1 = rows1[i]
                    print("[%s] (table:%s) source has record %s, but target does not have it !" % (time.ctime(), table_name, str(rec1)))
                    foundDiff = True
                elif i < len(rows2):
                    rec2 = rows2[i]
                    print("[%s] (table:%s) target has record %s, but source does not have it !" % (time.ctime(), table_name, str(rec2)))
                    foundDiff = True
            if len(rows1) < fetchCount:
                done1 = True
            if len(rows2) < fetchCount:
                done2 = True
            t3 = time.time()
            comptime += t3 - t2
            if foundDiff or done1 or done2:
                break
        if not foundDiff:
            print("[%s] (table:%s) records are same" % (time.ctime(), table_name))
        if showTime and debug:
            print("(table:%s) fetch time: %s" % (table_name,str(fetchtime)))
            print("(table:%s) fetch time 1: %s" % (table_name,str(ftime1)))
            print("(table:%s) fetch time 2: %s" % (table_name,str(ftime2)))
            print("(table:%s) comp time: %s" % (table_name,str(comptime)))
        return True
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        # print(str(err))
        pass
    return False

# return True if compare successfully, and False if error.
def compareTable(conn1, conn2, table_name):
    try:
        cols = getColNames(conn1, table_name)
        if cols is None:
            return False
        colist = ",".join(cols)
        csr1 = conn1.cursor()
        csr2 = conn1.cursor()
        ret = compareTableCursor(csr1, csr2, table_name, colist)
        csr1.close()
        csr2.close()
        return ret
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        # print(str(err))
        pass
    return False

def getCDCEndPoint(ipport):
    return "http://"+ipport+"/kunlun_cdc"

# return the response object if success, and None if fail
def postRequests(url, reqdata, debug=False, maxtry=10):
    # TODO: Add handle for debug
    current_frame = inspect.currentframe()
    func_name = inspect.getouterframes(current_frame)[1][3]
    i = 0
    while i < maxtry:
        try:
            r = requests.post(url, data=reqdata)
            if r.ok:
                #if debug:
                #    print('debug info(%s): ' % func_name + r.text)
                return r
        except requests.exceptions.RequestException as ex:
            # TODO: print/show the error
            pass
        time.sleep(10)
        i += 1
    return None

# return the ip:port if success, and return None if fail or not found primary.
def getCDCPrimary(urls, debug=False):
    urllist=urls.split(",")
    reqobj = {
        "version": "1.0",
        "job_id": "",
        "job_type": "get_leader",
        "timestamp": str(getTime()),
        "user_name": "test"
        }
    reqstr = json.dumps(reqobj)
    for u in urllist:
        u = getCDCEndPoint(u)
        r = postRequests(u, reqstr, debug)
        if r is None:
            continue
        repobj = r.json()
        if debug:
            print("get_leader response:"+str(repobj))
        if repobj['error_code'] == '0':
            return repobj['attachment']['ipPort']
    return None

# THe cursor should be just created
# it returns a gtid, and start transaction with consistent snapshot in cursor
# If there is database error, return None
def getMySQLGTID(cur):
    try:
        cur.execute('flush table with read lock')
        #cur.fetchall()
        cur.execute('select @@gtid_executed')
        row = cur.fetchall()[0]
        gtid = getString(row[0])
        cur.execute("set transaction_isolation='REPEATABLE-READ'")
        cur.execute('start transaction with consistent snapshot')
        cur.execute('unlock tables')
        return gtid
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        # print(str(err))
        pass
    return None

def get_master_conn(metaseeds, user, password, debug=False):
    for addr in metaseeds.split(','):
        parts = addr.split(':')
        host = parts[0]
        port = 3306
        if len(parts) > 1:
            port = int(parts[1])
        if debug:
            print("check %s:%d" % (host, port))
        mysql_conn_params = get_mysql_conn_params(host, port, user, password, 'Kunlun_Metadata_DB')
        conn = None
        csr = None
        try:
            conn = mysql.connector.connect(**mysql_conn_params)
            csr = conn.cursor()
            csr.execute("select @@super_read_only")
            row = csr.fetchone()
            if row is None or int(row[0]) == 1:
                csr.close()
                csr = None
                conn.close()
                conn = None
                continue
            else:
                if debug:
                    print("%s:%s is master" % (host, str(port)))
                csr.close()
                return conn
        except mysql.connector.errors.Error as err:
            if conn is not None:
                conn.close()
            if debug:
                print("error:"+str(err))
            continue
    return None

def getProxySQLShardId(metaseeds, cluster_name, debug=False):
    conn = None
    try:
        conn = get_master_conn(metaseeds, 'pgx', 'pgx_pwd', debug)
        cur = conn.cursor()
        query = "select a.id from shards a, db_clusters b where a.db_cluster_id=b.id and b.name='%s' limit 1" % cluster_name
        if debug:
            print("get shard id query: "+query)
        cur.execute(query)
        row = cur.fetchone()
        ret = None
        if row is not None:
            ret = row[0]
        cur.close()
        conn.close()
        return ret
    except mysql.connector.errors.Error as err:
        if conn is not None:
            conn.close()
        if debug:
            print("error: "+str(err))
        pass
    return None

# THe cursor should be just created
# it returns a gtid, and start transaction with consistent snapshot in cursor
# If there is database error, return None
def getKlustronGTIDs(cur):
    try:
        cur.execute("set transaction_isolation='repeatable read'")
        cur.execute('start transaction with snapshot')
        #cur.fetchall()
        cur.execute("show status like 'Binlog_snapshot_gtid_executed' ")
        rows = cur.fetchall()
        gtids = []
        for row in rows:
            gtids.append([str(row[2]), getString(row[1])])
        return gtids
    except mysql.connector.errors.Error as err:
        # TODO: print/show the error
        # print(str(err))
        pass
    return None

# Return the state object if success, and None if error.
def cdcGetJobState(ipport, metadb, cluster_name, dump_tables, debug=False):
    reqobj = {
        "version": "1.0",
        "job_id": "",
        "job_type": "get_job_state",
        "timestamp": str(getTime()),
        "user_name": "test",
        "paras": {
            "meta_db": metadb,
            "cluster_name": cluster_name,
            "dump_tables": dump_tables
            }
        }
    reqstr = json.dumps(reqobj)
    endp = getCDCEndPoint(ipport)
    r = postRequests(endp, reqstr, debug)
    if r is None:
        return None
    repobj = r.json()
    if debug:
        print("get_job_state response:"+str(repobj))
    stateobj = json.loads(repobj['attachment'][0]['sync_state'])
    return {
        "error_code": repobj['error_code'],
        "error_info": repobj['error_info'],
        "status": repobj['status'],
        "stateobj": stateobj
            }

# wait until the dump_state is 'stop by manual'
def waitForStopDump(ipport, metadb, cluster_name, dump_tables, debug=False):
    while True:
        r = cdcGetJobState(ipport, metadb, cluster_name, dump_tables, debug)
        if r is None:
            if debug:
                print("bad return for get_job_state")
            time.sleep(5)
            continue
        errcode = r['error_code']
        if not errcode == '0':
            time.sleep(5)
            continue
        stateobj = r['stateobj']
        dumpstate = stateobj['dump_state']
        if dumpstate == 'stop by manual':
            break
        time.sleep(5)
        continue

# wait until the dispatch_state is 'stop by manual'
def waitForGTIDPos(ipport, metadb, cluster_name, dump_tables, debug=False):
    while True:
        r = cdcGetJobState(ipport, metadb, cluster_name, dump_tables, debug)
        if r is None:
            if debug:
                print("bad return code for get_job_state")
            time.sleep(5)
            continue
        errcode = r['error_code']
        if not errcode == '0':
            time.sleep(5)
            continue
        stateobj = r['stateobj']
        state = stateobj['dispatch_state']
        if state == 'stop by manual':
            break
        time.sleep(5)
        continue

# Return true if the requests sent successfully, and return ok. False otherwise.
def cdcStopDumpJob(ipport, metadb, cluster_name, dump_tables, debug=False):
    reqobj = {
        "version": "1.0",
        "job_id": "",
        "job_type": "stop_dump_job",
        "timestamp": str(getTime()),
        "user_name": "test",
        "paras": {
            "meta_db": metadb,
            "cluster_name": cluster_name,
            "dump_tables": dump_tables
            }
        }
    reqstr = json.dumps(reqobj)
    endp = getCDCEndPoint(ipport)
    r = postRequests(endp, reqstr, debug)
    if r is None:
        if debug:
            print("bad return for stop_dump_job")
        return False
    repobj = r.json()
    if debug:
        print("stop_dump_job response:"+str(repobj))
    errcode = repobj['error_code']
    status = repobj['status']
    if errcode == '0' and status == 'Done':
        return True
    else:
        return False

# Return true if the requests sent successfully, and return ok. False otherwise.
def cdcStopGtidsPos(ipport, metadb, cluster_name, dump_tables, gtidspos, debug=False):
    reqobj = {
        "version": "1.0",
        "job_id": "",
        "job_type": "stop_gtids_pos",
        "timestamp": str(getTime()),
        "user_name": "test",
        "paras": {
            "meta_db": metadb,
            "cluster_name": cluster_name,
            "dump_tables": dump_tables,
            "gtids_pos": gtidspos
            }
        }
    reqstr = json.dumps(reqobj)
    endp = getCDCEndPoint(ipport)
    r = postRequests(endp, reqstr, debug)
    if r is None:
        if debug:
            print("bad return code for stop_gtids_pos")
        return False
    repobj = r.json()
    if debug:
        print("stop_gtids_pos response:"+str(repobj))
    errcode = repobj['error_code']
    status = repobj['status']
    if errcode == '0' and status == 'Done':
        return True
    else:
        return False

# Return true if the requests sent successfully, and return ok. False otherwise.
def cdcStartDispatchWrite(ipport, metadb, cluster_name, dump_tables, debug=False):
    reqobj = {
        "version": "1.0",
        "job_id": "",
        "job_type": "start_dispatch_write",
        "timestamp": str(getTime()),
        "user_name": "test",
        "paras": {
            "meta_db": metadb,
            "cluster_name": cluster_name,
            "dump_tables": dump_tables
            }
        }
    reqstr = json.dumps(reqobj)
    endp = getCDCEndPoint(ipport)
    r = postRequests(endp, reqstr, debug)
    if r is None:
        if debug:
            print("bad return code for start_dispatch_write")
        return False
    repobj = r.json()
    if debug:
        print("start_dispatch_write response:"+str(repobj))
    errcode = repobj['error_code']
    status = repobj['status']
    if errcode == '0' and status == 'Done':
        return True
    else:
        return False

# the following are not used directly by util, but useful for debugging
# Return true if the requests sent successfully, and return ok. False otherwise.
def cdcDelDumpTable(ipport, metadb, cluster_name, dump_tables, debug=False):
    reqobj = {
        "version": "1.0",
        "job_id": "",
        "job_type": "del_dump_table",
        "timestamp": str(getTime()),
        "user_name": "test",
        "paras": {
            "meta_db": metadb,
            "cluster_name": cluster_name,
            "dump_tables": dump_tables
            }
        }
    reqstr = json.dumps(reqobj)
    endp = getCDCEndPoint(ipport)
    r = postRequests(endp, reqstr, debug)
    if r is None:
        if debug:
            print("bad return for del_dump_table")
        return False
    repobj = r.json()
    if debug:
        print("del_dump_table response:"+str(repobj))
    errcode = repobj['error_code']
    status = repobj['status']
    if errcode == '0' and status == 'Done':
        return True
    else:
        return False


def runThreads(thrpairs, debug=False, threshold=10, sleep=1):
    nowthrs = []
    while len(thrpairs) > 0:
        thrpair = thrpairs.pop(0)
        thr = thrpair[0]
        info = thrpair[1]
        while len(nowthrs) >= threshold:
            time.sleep(sleep)
            nowthrs = joinThreads(nowthrs)
        if debug:
            print(info)
        nowthrs.append(thr)
        thr.start()
    for thr in nowthrs:
        thr.join()

def joinThreads(thrs):
    retthrs = []
    for thr in thrs:
        thr.join(0)
        if thr.is_alive():
            retthrs.append(thr)
    return retthrs

# job_arg has 3 members:
# jobpairs: lists of two-item-lists
# joblock: a lock object used for operating the jobpairs
# more: means the jobpairs will be added by outside, when more is False, no add any more.
class ThreadMaintainer(threading.Thread):
    def __init__(self, job_arg, run_arg):
        threading.Thread.__init__(self)
        self.job_arg = job_arg
        if run_arg is None:
            self.run_arg = object()
        else:
            self.run_arg = run_arg
    def run(self):
        threshold = self.run_arg.get("threshold", 10)
        sleep = self.run_arg.get("sleep", 1)
        debug = self.run_arg.get("debug", False)
        jobpairs = self.job_arg["jobpairs"]
        joblock = self.job_arg["joblock"]
        nowthrs = []
        thrpairs = []
        while self.job_arg['more'] or len(jobpairs) > 0:
            joblock.acquire()
            while len(jobpairs) > 0:
                if debug:
                    print("fetch new job from outside")
                thrpairs.append(jobpairs.pop(0))
            joblock.release()
            while len(thrpairs) > 0:
                thrpair = thrpairs.pop(0)
                thr = thrpair[0]
                info = thrpair[1]
                while len(nowthrs) >= threshold:
                    time.sleep(sleep)
                    nowthrs = joinThreads(nowthrs)
                if debug:
                    print(info)
                    print("run new job")
                nowthrs.append(thr)
                thr.start()
            time.sleep(sleep)
        for thr in nowthrs:
            thr.join()
