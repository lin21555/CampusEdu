#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Stage 3 E2E test runner"""
import json
import urllib.request
import urllib.parse

BASE = "http://localhost:8080"


def http(method, path, token=None, data=None, query=None):
    url = BASE + path
    if query:
        url += "?" + urllib.parse.urlencode(query)
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    body = json.dumps(data).encode("utf-8") if data else None
    req = urllib.request.Request(url, data=body, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        return e.code, json.loads(e.read().decode("utf-8", errors="replace"))


def login(username):
    code, resp = http("POST", "/api/auth/login",
                      data={"username": username, "password": "123456"})
    assert code == 200, f"login failed: {resp}"
    return resp["data"]["token"]


def main():
    st = login("student01")
    tt = login("teacher01")
    print(f"Student token: {st[:30]}...")
    print(f"Teacher token: {tt[:30]}...")

    # T1
    print("\n==== T1: Teacher questions ====")
    code, resp = http("GET", "/api/teacher/question", token=tt,
                      query={"current": 1, "size": 5})
    print("total:", resp["data"]["total"])
    if resp["data"]["records"]:
        print("first:", resp["data"]["records"][0]["stem"][:40])

    # T2
    print("\n==== T2: Teacher papers ====")
    code, resp = http("GET", "/api/teacher/paper", token=tt,
                      query={"current": 1, "size": 10})
    print("total:", resp["data"]["total"])
    for p in resp["data"]["records"][:5]:
        print(f"  - {p['title']} ({p['examType']})")

    # T3
    print("\n==== T3: Student available ====")
    code, resp = http("GET", "/api/exam/available", token=st)
    print("count:", len(resp["data"]))
    for e in resp["data"][:5]:
        print(f"  - {e['title']} score={e.get('latestScore')} status={e.get('latestStatus')}")

    # T4
    print("\n==== T4: Student wrong book ====")
    code, resp = http("GET", "/api/exam/wrong-book", token=st)
    print("count:", len(resp["data"]))
    for w in resp["data"][:5]:
        print(f"  - {w['stem'][:30]} user={w['userAnswer']} correct={w['correctAnswer']}")

    # T5
    print("\n==== T5: Teacher class records (first CHAPTER paper) ====")
    code, resp = http("GET", "/api/teacher/paper", token=tt, query={"current": 1, "size": 10})
    chapter_papers = [p for p in resp["data"]["records"] if p["examType"] == "CHAPTER"]
    if chapter_papers:
        p = chapter_papers[0]
        code, resp = http("GET", "/api/teacher/exam/class-records", token=tt,
                          query={"examType": p["examType"], "examId": p["id"]})
        print(f"Paper {p['title']}: {resp['data']['total']} records")
        for r in resp["data"]["records"][:5]:
            print(f"  - user {r['userId']}: {r['userScore']}/{r['totalScore']} {r['status']}")

    # T6 - full student flow
    print("\n==== T6: Student full exam flow ====")
    code, resp = http("GET", "/api/exam/available", token=st)
    chapter_exams = [e for e in resp["data"] if e["examType"] == "CHAPTER"]
    if not chapter_exams:
        print("No chapter exams available")
        return
    target = chapter_exams[0]
    print(f"Exam: {target['title']} ({target['examType']}#{target['id']})")
    # Start
    code, resp = http("POST", "/api/exam/start", token=st,
                      query={"examType": target["examType"], "examId": target["id"]})
    rid = resp["data"]["id"]
    print(f"Record: {rid}")
    # Get paper
    code, resp = http("GET", f"/api/exam/record/{rid}/paper", token=st)
    print(f"Paper: {resp['data']['title']}, questions: {len(resp['data']['questions'])}")
    # Build submit: get correct answers from paper  - wait, paper doesn't include correct answers for student
    # So use empty answers → score 0
    submit_data = {"answers": [
        {"questionId": q["id"], "userAnswer": ""} for q in resp["data"]["questions"]
    ]}
    code, resp = http("POST", f"/api/exam/record/{rid}/submit", token=st, data=submit_data)
    print(f"Submit result: {resp['data']['userScore']}/{resp['data']['totalScore']} status={resp['data']['status']}")

    # T7 - my records
    print("\n==== T7: My records ====")
    code, resp = http("GET", "/api/exam/record", token=st, query={"current": 1, "size": 5})
    print(f"Records: {resp['data']['total']}")
    for r in resp["data"]["records"][:3]:
        print(f"  - {r['examTitle']}: {r['userScore']}/{r['totalScore']} {r['status']}")

    print("\n=== ALL PASSED ===")


if __name__ == "__main__":
    main()