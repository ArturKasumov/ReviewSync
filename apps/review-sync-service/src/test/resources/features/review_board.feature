Feature: GitLab merge requests on the shared review board

  Scenario: An open request moves to the closed list and notifies the board
    Given the board has a live connection
    When GitLab sends "open" for request 42 titled "Prepare launch"
    Then the webhook returns 202
    And the board receives a change notification
    And the "OPEN" list contains request 42 titled "Prepare launch" at "https://gitlab.example.com/team/demo/-/merge_requests/42"
    And the "CLOSE" list is empty
    When GitLab sends "close" for request 42 titled "Launch complete" at "http://gitlab.example.com/team/demo/-/merge_requests/42"
    Then the webhook returns 202
    And the board receives a change notification
    And the "OPEN" list is empty
    And the "CLOSE" list contains request 42 titled "Launch complete" at "http://gitlab.example.com/team/demo/-/merge_requests/42"

  Scenario: Repeated deliveries do not notify the board
    Given the board has a live connection
    When GitLab sends "open" for request 42 titled "Original"
    Then the webhook returns 202
    And the board receives a change notification
    When GitLab sends "open" for request 42 titled "Repeated"
    Then the webhook returns 202
    When GitLab sends "close" for request 42 titled "Closed"
    Then the webhook returns 202
    And the board receives a change notification
    When GitLab sends "close" for request 42 titled "Repeated close"
    Then the webhook returns 202
    And the board receives no change notification

  Scenario: Repeated deliveries preserve the data of the first event that changed the status
    When GitLab sends "open" for request 42 titled "Original open"
    And GitLab sends "open" for request 42 titled "Duplicate open"
    Then the webhook returns 202
    And the "OPEN" list contains request 42 titled "Original open" at "https://gitlab.example.com/team/demo/-/merge_requests/42"
    When GitLab sends "close" for request 42 titled "Original close"
    And GitLab sends "close" for request 42 titled "Duplicate close"
    Then the webhook returns 202
    And the "CLOSE" list contains request 42 titled "Original close" at "https://gitlab.example.com/team/demo/-/merge_requests/42"
    And the "OPEN" list is empty

  Scenario: An earlier close is final when the open is delivered late
    When GitLab sends "close" for request 42 titled "Already closed"
    Then the webhook returns 202
    When GitLab sends "open" for request 42 titled "Late open"
    Then the webhook returns 202
    And the "OPEN" list is empty
    And the "CLOSE" list contains request 42 titled "Already closed" at "https://gitlab.example.com/team/demo/-/merge_requests/42"

  Scenario: Unsupported merge request actions leave the board unchanged
    Given an open request 42 titled "Review API"
    When GitLab sends "merge" for request 42 titled "Merged"
    Then the webhook returns 202
    When GitLab sends "reopen" for request 43 titled "Reopened"
    Then the webhook returns 202
    When GitLab sends this signed payload:
      """
      {"object_kind":"merge_request","project":{"id":123},"object_attributes":{"action":"update","iid":"unused"}}
      """
    Then the webhook returns 400
    When GitLab sends this signed payload:
      """
      {"object_kind":"merge_request","project":{"id":123},"object_attributes":{"action":"update","iid":42}}
      """
    Then the webhook returns 202
    And the "OPEN" list contains request 42 titled "Review API" at "https://gitlab.example.com/team/demo/-/merge_requests/42"
    And the "CLOSE" list is empty

  Scenario: A future merge request action is ignored
    When GitLab sends this signed payload:
      """
      {"object_kind":"merge_request","project":{"id":123},"object_attributes":{"action":"future_action","iid":42}}
      """
    Then the webhook returns 202
    And the "OPEN" list is empty
    And the "CLOSE" list is empty

  Scenario: An event without a registered handler is rejected
    Given an open request 42 titled "Review API"
    When GitLab sends this signed payload:
      """
      {"object_kind":"build","project_id":123,"project":{"id":123}}
      """
    Then the webhook returns 400
    And the "OPEN" list contains request 42 titled "Review API" at "https://gitlab.example.com/team/demo/-/merge_requests/42"
    And the "CLOSE" list is empty

  Scenario: Two projects can have the same merge request number
    Given an open request 42 titled "Website"
    When GitLab sends this payload signed with the second project's token:
      """
      {"object_kind":"merge_request","event_type":"merge_request","project":{"id":456,"name":"Mobile"},"object_attributes":{"action":"open","id":7,"iid":42,"title":"Mobile","url":"https://gitlab.example.com/team/mobile/-/merge_requests/42","state":"opened"},"changes":{}}
      """
    Then the webhook returns 202
    And the opened list contains request 42 from projects 123 and 456 in that order
    When GitLab sends "close" for request 42 titled "Website closed"
    Then the webhook returns 202
    And the "OPEN" list contains only request 42 from project 456
    And the "CLOSE" list contains only request 42 from project 123

  Scenario: A token for one project cannot sign a delivery for another configured project
    When GitLab sends this signed payload:
      """
      {"object_kind":"merge_request","project":{"id":456},"object_attributes":{"action":"open","iid":42,"title":"Other project","url":"https://gitlab.example.com/team/other/-/merge_requests/42"}}
      """
    Then the webhook returns 401
    And the "OPEN" list is empty
    When GitLab sends this signed payload:
      """
      {"object_kind":"merge_request","project":{"id":456},"object_attributes":{"action":"open","iid":"42"}}
      """
    Then the webhook returns 400
    And the "OPEN" list is empty

  Scenario: An unconfigured project is rejected
    When GitLab sends this signed payload:
      """
      {"object_kind":"merge_request","project":{"id":789},"object_attributes":{"action":"open","iid":42,"title":"Unknown project","url":"https://gitlab.example.com/team/other/-/merge_requests/42"}}
      """
    Then the webhook returns 403
    And the webhook returns error code "REVIEW_SYNC_004" with reason "GITLAB_PROJECT_NOT_CONFIGURED" and no field errors
    And the "OPEN" list is empty

  Scenario: A merge request requires the nested project ID
    When GitLab sends this signed payload:
      """
      {"object_kind":"merge_request","project_id":123,"object_attributes":{"action":"open","iid":42,"title":"Review API","url":"https://gitlab.example.com/team/demo/-/merge_requests/42"}}
      """
    Then the webhook returns 400
    And the "OPEN" list is empty

  Scenario Outline: Missing and non-positive project IDs are rejected
    When GitLab sends this signed payload:
      """
      {"object_kind":"build","project":<project>}
      """
    Then the webhook returns 400
    And the "OPEN" list is empty

    Examples:
      | project     |
      | null        |
      | {}          |
      | {"id":null} |
      | {"id":0}    |
      | {"id":-1}   |

  Scenario: A delivery with only X-Gitlab-Token is rejected
    When GitLab sends this payload with X-Gitlab-Token only:
      """
      {"object_kind":"merge_request","project":{"id":123},"object_attributes":{"action":"open","iid":42,"title":"Unsigned","url":"https://gitlab.example.com/demo"}}
      """
    Then the webhook returns 401
    And the "OPEN" list is empty

  Scenario: Malformed JSON is rejected before signature verification
    When GitLab sends this payload with X-Gitlab-Token only:
      """
      {"object_kind":"merge_request"} {"project":{"id":123}}
      """
    Then the webhook returns 400
    When GitLab sends this signed payload:
      """
      {"object_kind":"merge_request"} {"project":{"id":123}}
      """
    Then the webhook returns 400
    And the "OPEN" list is empty

  Scenario Outline: Binding a webhook DTO rejects invalid JSON field values
    When GitLab sends this signed payload:
      """
      {"object_kind":"merge_request","project":{"id":<project_id>},"object_attributes":{"action":"open","iid":<iid>,"title":<title>,"url":"https://gitlab.example.com/team/demo/-/merge_requests/42"}}
      """
    Then the webhook returns 400
    And the "OPEN" list is empty

    Examples:
      | project_id | iid                 | title   |
      | "123"      | 42                  | "Board" |
      | 123        | "42"                | "Board" |
      | 123        | 42.0                | "Board" |
      | 123        | 9223372036854775808 | "Board" |
      | 123        | 42                  | 100     |
      | 123        | 42                  | null    |

  Scenario Outline: Missing event fields are rejected
    When GitLab sends this signed payload:
      """
      <payload>
      """
    Then the webhook returns 400
    And the "OPEN" list is empty

    Examples:
      | payload                                                                     |
      | null                                                                        |
      | {"project":{"id":123}}                                                      |
      | {"object_kind":"merge_request","project":{"id":123}}                        |
      | {"object_kind":"merge_request","project":{"id":123},"object_attributes":{}} |

  Scenario: Duplicate JSON fields are rejected
    When GitLab sends this signed payload:
      """
      {"object_kind":"merge_request","project":{"id":123},"object_attributes":{"action":"open","action":"close"}}
      """
    Then the webhook returns 400
    And the "OPEN" list is empty

  Scenario: A delivery with conflicting project IDs is rejected
    When GitLab sends this signed payload:
      """
      {"object_kind":"merge_request","project":{"id":123,"id":456},"object_attributes":{"action":"open","iid":42}}
      """
    Then the webhook returns 400
    And the "OPEN" list is empty

  Scenario Outline: An open request requires a validated link
    When GitLab sends "open" for request 42 titled "Invalid link" at "<url>"
    Then the webhook returns 400
    And the "OPEN" list is empty

    Examples:
      | url                            |
      | /team/demo/-/merge_requests/42 |
      | javascript:alert(1)            |
      | https:relative                 |

  Scenario: The board pages the selected status by decreasing request number
    Given the project has open requests 1 through 26
    And a closed request 27
    When the client requests page 0 of the "OPEN" list
    Then the page contains 25 requests from 26 through 2 with more results
    When the client requests page 1 of the "OPEN" list
    Then the page contains 1 requests from 1 through 1 with no more results

  Scenario: The client chooses the page size
    Given the project has open requests 1 through 26
    When the client requests page 0 of the "OPEN" list with size 13
    Then the list returns 200
    And the page contains 13 requests from 26 through 14 with more results
    When the client requests page 1 of the "OPEN" list with size 13
    Then the list returns 200
    And the page contains 13 requests from 13 through 1 with no more results

  Scenario: Page numbers and sizes above twenty-five are supported
    Given the project has open requests 1 through 2
    When the client requests page 26 of the "OPEN" list with size 25
    Then the list returns 200
    And the page contains 0 requests from 0 through 1 with no more results
    When the client requests page 0 of the "OPEN" list with size 100
    Then the list returns 200
    And the page contains 2 requests from 2 through 1 with no more results

  Scenario Outline: Invalid page sizes are rejected
    When the client requests page 0 of the "OPEN" list with size <size>
    Then the list returns 400

    Examples:
      | size |
      | 0    |
      | -1   |

  Scenario: REST rejects actions outside the supported board states
    When the client requests page 0 of the "MERGE" list with size 25
    Then the list returns 400

  Scenario: The board can read changes missed while disconnected
    Given the board has a live connection
    When the board disconnects
    And GitLab sends "close" for request 42 titled "Closed while away"
    Then the webhook returns 202
    When the board reconnects
    Then the board receives a ready event
    And the "CLOSE" list contains request 42 titled "Closed while away" at "https://gitlab.example.com/team/demo/-/merge_requests/42"

  @commit_failure
  Scenario: A transaction that fails to commit is reported as a server error
    Given the board has a live connection
    And PostgreSQL will reject the next request at commit
    When GitLab sends "open" for request 42 titled "Cannot commit"
    Then the webhook returns 500
    And the webhook returns error code "REVIEW_SYNC_001" with reason "INTERNAL_ERROR" and no field errors
    And the "OPEN" list is empty
    And the board receives no change notification

  Scenario: REST rejects unsupported status and negative page
    When the client requests page 0 of the "merged" list
    Then the list returns 400
    When the client requests page -1 of the "OPEN" list
    Then the list returns 400
